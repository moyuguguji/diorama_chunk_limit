package com.dioramachunklimit;

import java.util.concurrent.atomic.AtomicInteger;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ChunkLimitConfig {
    public static final int MIN_GRID_SIZE = 1;
    public static final int MAX_GRID_SIZE = 65;
    public static final int DEFAULT_GRID_SIZE = 3;

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue CHUNK_GRID_SIZE;
    public static final ModConfigSpec.EnumValue<DisplayMode> DISPLAY_MODE;
    public static final ModConfigSpec.EnumValue<RangeShape> RANGE_SHAPE;
    public static final ModConfigSpec.BooleanValue HIDE_RADAR_IN_FOG;
    public static final ModConfigSpec.BooleanValue HIDE_TOOLTIP_IN_FOG;

    private static final AtomicInteger REVISION = new AtomicInteger(0);

    private ChunkLimitConfig() {
    }

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("big_map_display");
        ENABLED = builder
                .comment(
                        "Enable limiting displayed chunks on Diorama's fullscreen big map (MapScreen).",
                        "This ONLY affects big map display via Diorama's fog mask and does NOT slow down chunk baking or affect the minimap."
                )
                .define("enabled", true);
        CHUNK_GRID_SIZE = builder
                .comment(
                        "Number of chunks per side revealed around the player (N x N).",
                        "Examples: 1 = 1x1 (current chunk only), 3 = 3x3 (1 chunk around player), 5 = 5x5 (2 chunks around player).",
                        "Even numbers (e.g. 2 = 2x2, 4 = 4x4) are centered dynamically using the player's sub-chunk position."
                )
                .defineInRange("chunkGridSize", DEFAULT_GRID_SIZE, MIN_GRID_SIZE, MAX_GRID_SIZE);
        DISPLAY_MODE = builder
                .comment(
                        "How chunks are revealed on the big map.",
                        "EXPLORED: As you move, N x N chunks around you are permanently revealed and saved per world/dimension; previously explored areas stay visible.",
                        "AROUND_PLAYER: Only the live N x N chunks currently around the player are visible on the big map."
                )
                .defineEnum("displayMode", DisplayMode.EXPLORED);
        RANGE_SHAPE = builder
                .comment(
                        "Shape of the revealed chunk region around the player.",
                        "SQUARE: Exact N x N square of chunks (recommended).",
                        "CIRCLE: Circular region of diameter N chunks."
                )
                .defineEnum("rangeShape", RangeShape.SQUARE);
        HIDE_RADAR_IN_FOG = builder
                .comment("Hide mobs, items, and other players on the big map when they are inside fogged/unrevealed chunks (does not affect minimap).")
                .define("hideRadarInFog", true);
        HIDE_TOOLTIP_IN_FOG = builder
                .comment("Hide cursor block coordinate and biome tooltips on the big map when hovering over fogged/unrevealed chunks.")
                .define("hideTooltipInFog", true);
        builder.pop();

        SPEC = builder.build();
    }

    public enum DisplayMode {
        EXPLORED,
        AROUND_PLAYER
    }

    public enum RangeShape {
        SQUARE,
        CIRCLE
    }

    public static boolean isLimitActive() {
        return !SPEC.isLoaded() || ENABLED.get();
    }

    public static int chunkGridSize() {
        return SPEC.isLoaded() ? CHUNK_GRID_SIZE.get() : DEFAULT_GRID_SIZE;
    }

    public static DisplayMode displayMode() {
        return SPEC.isLoaded() ? DISPLAY_MODE.get() : DisplayMode.EXPLORED;
    }

    public static RangeShape rangeShape() {
        return SPEC.isLoaded() ? RANGE_SHAPE.get() : RangeShape.SQUARE;
    }

    public static boolean hideRadarInFog() {
        return !SPEC.isLoaded() || HIDE_RADAR_IN_FOG.get();
    }

    public static boolean hideTooltipInFog() {
        return !SPEC.isLoaded() || HIDE_TOOLTIP_IN_FOG.get();
    }

    public static int getRevision() {
        return REVISION.get();
    }

    public static void markChanged() {
        REVISION.incrementAndGet();
    }

    public static void saveAndNotify() {
        if (SPEC.isLoaded()) {
            SPEC.save();
        }
        markChanged();
    }

    public static void setEnabled(boolean enabled) {
        if (SPEC.isLoaded()) {
            ENABLED.set(enabled);
            saveAndNotify();
        }
    }

    public static void setChunkGridSize(int size) {
        int clamped = Math.max(MIN_GRID_SIZE, Math.min(MAX_GRID_SIZE, size));
        if (SPEC.isLoaded()) {
            CHUNK_GRID_SIZE.set(clamped);
            saveAndNotify();
        }
    }

    public static void setDisplayMode(DisplayMode mode) {
        if (SPEC.isLoaded()) {
            DISPLAY_MODE.set(mode);
            saveAndNotify();
        }
    }

    public static void setRangeShape(RangeShape shape) {
        if (SPEC.isLoaded()) {
            RANGE_SHAPE.set(shape);
            saveAndNotify();
        }
    }

    public static void setHideRadarInFog(boolean hide) {
        if (SPEC.isLoaded()) {
            HIDE_RADAR_IN_FOG.set(hide);
            saveAndNotify();
        }
    }

    public static void setHideTooltipInFog(boolean hide) {
        if (SPEC.isLoaded()) {
            HIDE_TOOLTIP_IN_FOG.set(hide);
            saveAndNotify();
        }
    }

    public static void resetDefaults() {
        if (SPEC.isLoaded()) {
            ENABLED.set(true);
            CHUNK_GRID_SIZE.set(DEFAULT_GRID_SIZE);
            DISPLAY_MODE.set(DisplayMode.EXPLORED);
            RANGE_SHAPE.set(RangeShape.SQUARE);
            HIDE_RADAR_IN_FOG.set(true);
            HIDE_TOOLTIP_IN_FOG.set(true);
            saveAndNotify();
        }
    }
}
