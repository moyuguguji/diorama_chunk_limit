package com.dioramachunklimit;

import dev.diorama.Facing;
import dev.diorama.MapSession;
import dev.diorama.Projection;
import dev.diorama.bake.TileKey;
import dev.diorama.render.MapLevel;
import dev.diorama.render.MapViewport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Render-thread context active ONLY while Diorama's fullscreen {@code MapScreen} draws its viewport.
 * Keeps the minimap and background tile baking 100% untouched.
 */
public final class BigMapMaskContext {
    private static final int MASK_SIZE = 256;

    private static boolean active;
    private static long stamp;
    private static double refY;
    private static ChunkLimitConfig.DisplayMode mode = ChunkLimitConfig.DisplayMode.EXPLORED;
    private static ChunkLimitConfig.RangeShape shape = ChunkLimitConfig.RangeShape.SQUARE;
    private static int gridSize = ChunkLimitConfig.DEFAULT_GRID_SIZE;
    private static double playerX;
    private static double playerZ;
    private static int liveMinCx;
    private static int liveMaxCx;
    private static int liveMinCz;
    private static int liveMaxCz;
    private static boolean hasPlayer;
    private static @Nullable DiscoveredChunks.DimensionSet discovered;

    private BigMapMaskContext() {
    }

    public static void begin(String dimension, MapLevel level, MapViewport.View view, boolean elsewhere) {
        if (!ChunkLimitConfig.isLimitActive()) {
            active = false;
            return;
        }
        mode = ChunkLimitConfig.displayMode();
        shape = ChunkLimitConfig.rangeShape();
        gridSize = ChunkLimitConfig.chunkGridSize();

        Entity viewer = MapSession.viewer();
        if (viewer == null) {
            viewer = Minecraft.getInstance().player;
        }
        hasPlayer = viewer != null && !elsewhere;
        if (hasPlayer) {
            playerX = viewer.getX();
            playerZ = viewer.getZ();
            liveMinCx = ChunkRangeHelper.axisMin(playerX, gridSize);
            liveMaxCx = liveMinCx + Math.max(1, gridSize) - 1;
            liveMinCz = ChunkRangeHelper.axisMin(playerZ, gridSize);
            liveMaxCz = liveMinCz + Math.max(1, gridSize) - 1;
        }

        refY = computeReferenceY(level, view, viewer, elsewhere);
        discovered = mode == ChunkLimitConfig.DisplayMode.EXPLORED ? DiscoveredChunks.forDimension(dimension) : null;

        long s = 0x9E3779B97F4A7C15L;
        s = mix(s, ChunkLimitConfig.getRevision());
        s = mix(s, mode.ordinal());
        s = mix(s, shape.ordinal());
        s = mix(s, gridSize);
        s = mix(s, dimension.hashCode());
        s = mix(s, Projection.facing().turns);
        s = mix(s, Math.round(refY));
        if (mode == ChunkLimitConfig.DisplayMode.EXPLORED) {
            s = mix(s, discovered == null ? -1 : discovered.version());
        } else if (hasPlayer) {
            s = mix(s, ChunkRangeHelper.windowKey(playerX, playerZ, gridSize));
        } else {
            s = mix(s, 0xCAFEBABEL);
        }
        // Ensure non-zero stamp so XORing with coverageVersion always differs from unmasked base.
        stamp = s == 0L ? 1L : s;
        active = true;
    }

    public static void end() {
        active = false;
        discovered = null;
    }

    public static boolean isActive() {
        return active;
    }

    public static long currentStamp() {
        return stamp;
    }

    /**
     * Applies the big map chunk visibility mask to Diorama's fog mask arrays right before
     * Diorama computes soft edges and uploads the mask to the GPU.
     */
    public static void applyToMask(
            int[] maskPixels,
            float[] remembered,
            boolean surface,
            double originU,
            double originV,
            double texel
    ) {
        if (!active) {
            return;
        }
        Facing facing = Projection.facing();
        boolean singleSample = texel <= 16.0;
        for (int j = 0; j < MASK_SIZE; j++) {
            double v0 = originV + j * texel;
            int row = j * MASK_SIZE;
            for (int i = 0; i < MASK_SIZE; i++) {
                int k = row + i;
                boolean hasKnown = (maskPixels[k] & 0xFF) != 0;
                boolean hasMemory = surface && remembered[k] != 0.0F;
                if (!hasKnown && !hasMemory) {
                    continue;
                }
                double u0 = originU + i * texel;
                boolean visible = singleSample
                        ? isMapPointVisible(u0 + texel * 0.5, v0 + texel * 0.5, facing)
                        : isMapRectVisible(u0, v0, u0 + texel, v0 + texel, facing);
                if (!visible) {
                    maskPixels[k] = 0xFF000000;
                    if (surface) {
                        remembered[k] = 0.0F;
                    }
                }
            }
        }
    }

    /**
     * Checks whether a world chunk is visible on the big map for the given dimension.
     * Used outside {@code MapViewport.draw} (e.g. filtering big map Radar blips and cursor tooltips).
     */
    public static boolean isChunkVisibleOnBigMap(String dimension, int chunkX, int chunkZ, boolean elsewhere) {
        if (!ChunkLimitConfig.isLimitActive()) {
            return true;
        }
        ChunkLimitConfig.DisplayMode currentMode = ChunkLimitConfig.displayMode();
        if (currentMode == ChunkLimitConfig.DisplayMode.EXPLORED) {
            DiscoveredChunks.DimensionSet set = DiscoveredChunks.forDimension(dimension);
            return set != null && set.contains(chunkX, chunkZ);
        }
        if (elsewhere) {
            return false;
        }
        Entity viewer = MapSession.viewer();
        if (viewer == null) {
            viewer = Minecraft.getInstance().player;
        }
        return viewer != null && ChunkRangeHelper.isWithinConfiguredRange(chunkX, chunkZ, viewer);
    }

    /**
     * Checks whether a map-space point (u, v) on the big map is currently visible (not hidden by our fog mask).
     */
    public static boolean isScreenMapPointVisible(
            String dimension,
            MapLevel level,
            MapViewport.View view,
            boolean elsewhere,
            double u,
            double v
    ) {
        if (!ChunkLimitConfig.isLimitActive()) {
            return true;
        }
        Entity viewer = MapSession.viewer();
        if (viewer == null) {
            viewer = Minecraft.getInstance().player;
        }
        double y = computeReferenceY(level, view, viewer, elsewhere);
        Facing facing = Projection.facing();
        double turnedZ = Projection.zAt(v, y);
        int worldX = Mth.floor(facing.worldX(u, turnedZ));
        int worldZ = Mth.floor(facing.worldZ(u, turnedZ));
        return isChunkVisibleOnBigMap(dimension, worldX >> 4, worldZ >> 4, elsewhere);
    }

    private static boolean isMapPointVisible(double u, double v, Facing facing) {
        double turnedZ = Projection.zAt(v, refY);
        int worldX = Mth.floor(facing.worldX(u, turnedZ));
        int worldZ = Mth.floor(facing.worldZ(u, turnedZ));
        int cx = worldX >> 4;
        int cz = worldZ >> 4;
        if (mode == ChunkLimitConfig.DisplayMode.EXPLORED) {
            return discovered != null && discovered.contains(cx, cz);
        }
        return hasPlayer && ChunkRangeHelper.isChunkInRange(cx, cz, playerX, playerZ, gridSize, shape);
    }

    private static boolean isMapRectVisible(double u0, double v0, double u1, double v1, Facing facing) {
        double tz0 = Projection.zAt(v0, refY);
        double tz1 = Projection.zAt(v1, refY);
        double minTz = Math.min(tz0, tz1);
        double maxTz = Math.max(tz0, tz1);

        double wxA = facing.worldX(u0, minTz);
        double wxB = facing.worldX(u1, maxTz);
        double wzA = facing.worldZ(u0, minTz);
        double wzB = facing.worldZ(u1, maxTz);

        int cx0 = Mth.floor(Math.min(wxA, wxB)) >> 4;
        int cx1 = Mth.floor(Math.max(wxA, wxB)) >> 4;
        int cz0 = Mth.floor(Math.min(wzA, wzB)) >> 4;
        int cz1 = Mth.floor(Math.max(wzA, wzB)) >> 4;

        if (mode == ChunkLimitConfig.DisplayMode.EXPLORED) {
            return discovered != null && discovered.containsAny(cx0, cz0, cx1, cz1);
        }
        if (!hasPlayer) {
            return false;
        }
        int ix0 = Math.max(cx0, liveMinCx);
        int ix1 = Math.min(cx1, liveMaxCx);
        int iz0 = Math.max(cz0, liveMinCz);
        int iz1 = Math.min(cz1, liveMaxCz);
        if (ix0 > ix1 || iz0 > iz1) {
            return false;
        }
        if (shape == ChunkLimitConfig.RangeShape.SQUARE) {
            return true;
        }
        for (int cx = ix0; cx <= ix1; cx++) {
            for (int cz = iz0; cz <= iz1; cz++) {
                if (ChunkRangeHelper.isChunkInRange(cx, cz, playerX, playerZ, gridSize, shape)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double computeReferenceY(MapLevel level, MapViewport.View view, @Nullable Entity viewer, boolean elsewhere) {
        if (view.layer() != TileKey.SURFACE) {
            return view.layer();
        }
        if (elsewhere || viewer == null) {
            return 64.0;
        }
        if (level.roofless()) {
            return viewer.getY();
        }
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel != null) {
            int bx = viewer.blockPosition().getX();
            int bz = viewer.blockPosition().getZ();
            if (clientLevel.hasChunk(bx >> 4, bz >> 4)) {
                int surfaceY = clientLevel.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz);
                if (surfaceY > clientLevel.getMinBuildHeight()) {
                    return surfaceY;
                }
            }
        }
        return viewer.getY();
    }

    private static long mix(long h, long v) {
        h ^= v + 0x9E3779B97F4A7C15L + (h << 6) + (h >>> 2);
        return h;
    }
}
