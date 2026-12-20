package com.dioramachunklimit;

import dev.diorama.MapSession;
import dev.diorama.WorldKey;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks chunks discovered by the player per world and dimension for big map display masking.
 * Purely tracks chunk coordinates (long keys) without interfering with Diorama's chunk snapshotting or tile baking.
 */
public final class DiscoveredChunks {
    private static final int MAGIC = 0x44434C31; // "DCL1"
    private static final long SAVE_INTERVAL_MS = 5_000L;

    private static @Nullable String activeWorldKey;
    private static final Map<String, DimensionSet> DIMENSIONS = new HashMap<>();

    private static long lastWindowKey = Long.MIN_VALUE;
    private static int lastConfigRevision = -1;
    private static @Nullable String lastDimension;
    private static long lastSaveCheckMs;

    private DiscoveredChunks() {
    }

    public static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null) {
            if (activeWorldKey != null) {
                flushAndClear();
            }
            return;
        }
        String worldKey = WorldKey.current(level);
        if (worldKey == null) {
            return;
        }
        ensureWorld(worldKey);

        Entity viewer = MapSession.viewer();
        if (viewer == null) {
            viewer = mc.player;
        }
        if (viewer == null) {
            return;
        }

        String dim = level.dimension().location().toString();
        int gridSize = ChunkLimitConfig.chunkGridSize();
        ChunkLimitConfig.RangeShape shape = ChunkLimitConfig.rangeShape();
        int revision = ChunkLimitConfig.getRevision();
        long windowKey = ChunkRangeHelper.windowKey(viewer.getX(), viewer.getZ(), gridSize);

        if (windowKey != lastWindowKey || revision != lastConfigRevision || !dim.equals(lastDimension)) {
            lastWindowKey = windowKey;
            lastConfigRevision = revision;
            lastDimension = dim;
            DimensionSet set = getOrLoad(worldKey, dim);
            set.revealAround(viewer.getX(), viewer.getZ(), gridSize, shape);
        }

        long now = System.currentTimeMillis();
        if (now - lastSaveCheckMs >= SAVE_INTERVAL_MS) {
            lastSaveCheckMs = now;
            saveDirty();
        }
    }

    public static void onJoinOrLeave() {
        flushAndClear();
    }

    public static void onShutdown() {
        flushAndClear();
    }

    public static @Nullable DimensionSet forDimension(String dimension) {
        String worldKey = activeWorldKey;
        if (worldKey == null) {
            worldKey = WorldKey.current();
            if (worldKey == null) {
                return null;
            }
            ensureWorld(worldKey);
        }
        return getOrLoad(worldKey, dimension);
    }

    public static int clearCurrentDimension() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return 0;
        }
        String dim = mc.level.dimension().location().toString();
        DimensionSet set = forDimension(dim);
        if (set == null) {
            return 0;
        }
        int cleared = set.size();
        set.clear();
        // Force immediate re-reveal of the chunks currently around the player on next tick.
        lastWindowKey = Long.MIN_VALUE;
        Entity viewer = MapSession.viewer();
        if (viewer == null) {
            viewer = mc.player;
        }
        if (viewer != null) {
            set.revealAround(viewer.getX(), viewer.getZ(), ChunkLimitConfig.chunkGridSize(), ChunkLimitConfig.rangeShape());
            lastWindowKey = ChunkRangeHelper.windowKey(viewer.getX(), viewer.getZ(), ChunkLimitConfig.chunkGridSize());
        }
        saveDirty();
        return cleared;
    }

    private static void ensureWorld(String worldKey) {
        if (worldKey.equals(activeWorldKey)) {
            return;
        }
        flushAndClear();
        activeWorldKey = worldKey;
    }

    private static DimensionSet getOrLoad(String worldKey, String dimension) {
        return DIMENSIONS.computeIfAbsent(dimension, dim -> {
            Path file = storageFile(worldKey, dim);
            DimensionSet set = new DimensionSet(file);
            set.load();
            return set;
        });
    }

    private static void saveDirty() {
        for (DimensionSet set : DIMENSIONS.values()) {
            set.saveIfDirty();
        }
    }

    private static void flushAndClear() {
        saveDirty();
        DIMENSIONS.clear();
        activeWorldKey = null;
        lastWindowKey = Long.MIN_VALUE;
        lastConfigRevision = -1;
        lastDimension = null;
    }

    private static Path storageFile(String worldKey, String dimension) {
        String safeDim = dimension.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_");
        if (safeDim.isEmpty()) {
            safeDim = "dimension";
        }
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve(DioramaChunkLimit.MOD_ID)
                .resolve(worldKey)
                .resolve(safeDim + ".bin");
    }

    /**
     * Per-dimension discovered chunk set with cached bounding box for fast O(1) zoom-out rejection.
     */
    public static final class DimensionSet {
        private final @Nullable Path file;
        private final LongOpenHashSet chunks = new LongOpenHashSet();
        private int minCx = Integer.MAX_VALUE;
        private int maxCx = Integer.MIN_VALUE;
        private int minCz = Integer.MAX_VALUE;
        private int maxCz = Integer.MIN_VALUE;
        private int version;
        private boolean dirty;

        public DimensionSet(@Nullable Path file) {
            this.file = file;
        }

        public int version() {
            return this.version;
        }

        public int size() {
            return this.chunks.size();
        }

        public boolean isEmpty() {
            return this.chunks.isEmpty();
        }

        public boolean contains(int chunkX, int chunkZ) {
            if (chunkX < this.minCx || chunkX > this.maxCx || chunkZ < this.minCz || chunkZ > this.maxCz) {
                return false;
            }
            return this.chunks.contains(chunkKey(chunkX, chunkZ));
        }

        /**
         * Returns true if any discovered chunk falls within the inclusive chunk rectangle [cx0..cx1] x [cz0..cz1].
         */
        public boolean containsAny(int cx0, int cz0, int cx1, int cz1) {
            if (this.chunks.isEmpty()) {
                return false;
            }
            int x0 = Math.max(cx0, this.minCx);
            int x1 = Math.min(cx1, this.maxCx);
            int z0 = Math.max(cz0, this.minCz);
            int z1 = Math.min(cz1, this.maxCz);
            if (x0 > x1 || z0 > z1) {
                return false;
            }
            long area = (long) (x1 - x0 + 1) * (z1 - z0 + 1);
            if (area <= this.chunks.size()) {
                for (int cx = x0; cx <= x1; cx++) {
                    for (int cz = z0; cz <= z1; cz++) {
                        if (this.chunks.contains(chunkKey(cx, cz))) {
                            return true;
                        }
                    }
                }
                return false;
            }
            LongIterator it = this.chunks.iterator();
            while (it.hasNext()) {
                long key = it.nextLong();
                int cx = (int) (key >> 32);
                int cz = (int) key;
                if (cx >= x0 && cx <= x1 && cz >= z0 && cz <= z1) {
                    return true;
                }
            }
            return false;
        }

        public boolean add(int chunkX, int chunkZ) {
            if (!this.chunks.add(chunkKey(chunkX, chunkZ))) {
                return false;
            }
            if (chunkX < this.minCx) this.minCx = chunkX;
            if (chunkX > this.maxCx) this.maxCx = chunkX;
            if (chunkZ < this.minCz) this.minCz = chunkZ;
            if (chunkZ > this.maxCz) this.maxCz = chunkZ;
            this.version++;
            this.dirty = true;
            return true;
        }

        public boolean revealAround(double playerX, double playerZ, int gridSize, ChunkLimitConfig.RangeShape shape) {
            int minX = ChunkRangeHelper.axisMin(playerX, gridSize);
            int maxX = minX + Math.max(1, gridSize) - 1;
            int minZ = ChunkRangeHelper.axisMin(playerZ, gridSize);
            int maxZ = minZ + Math.max(1, gridSize) - 1;
            boolean changed = false;
            for (int cx = minX; cx <= maxX; cx++) {
                for (int cz = minZ; cz <= maxZ; cz++) {
                    if (ChunkRangeHelper.isChunkInRange(cx, cz, playerX, playerZ, gridSize, shape)) {
                        changed |= this.add(cx, cz);
                    }
                }
            }
            return changed;
        }

        public void clear() {
            this.chunks.clear();
            this.minCx = Integer.MAX_VALUE;
            this.maxCx = Integer.MIN_VALUE;
            this.minCz = Integer.MAX_VALUE;
            this.maxCz = Integer.MIN_VALUE;
            this.version++;
            this.dirty = true;
        }

        public void load() {
            if (this.file == null || !Files.isRegularFile(this.file)) {
                return;
            }
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(new InflaterInputStream(Files.newInputStream(this.file))))) {
                int magic = in.readInt();
                if (magic != MAGIC) {
                    return;
                }
                int count = in.readInt();
                if (count < 0 || count > 10_000_000) {
                    return;
                }
                for (int i = 0; i < count; i++) {
                    long key = in.readLong();
                    int cx = (int) (key >> 32);
                    int cz = (int) key;
                    if (this.chunks.add(key)) {
                        if (cx < this.minCx) this.minCx = cx;
                        if (cx > this.maxCx) this.maxCx = cx;
                        if (cz < this.minCz) this.minCz = cz;
                        if (cz > this.maxCz) this.maxCz = cz;
                    }
                }
                this.version++;
                this.dirty = false;
            } catch (IOException e) {
                DioramaChunkLimit.LOGGER.warn("Failed to load discovered chunks from {}", this.file, e);
            }
        }

        public void saveIfDirty() {
            if (!this.dirty || this.file == null) {
                return;
            }
            try {
                Files.createDirectories(this.file.getParent());
                Path tmp = this.file.resolveSibling(this.file.getFileName().toString() + ".tmp");
                try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new DeflaterOutputStream(Files.newOutputStream(tmp))))) {
                    out.writeInt(MAGIC);
                    out.writeInt(this.chunks.size());
                    LongIterator it = this.chunks.iterator();
                    while (it.hasNext()) {
                        out.writeLong(it.nextLong());
                    }
                }
                Files.move(tmp, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                this.dirty = false;
            } catch (IOException e) {
                DioramaChunkLimit.LOGGER.warn("Failed to save discovered chunks to {}", this.file, e);
            }
        }
    }
}
