package com.dioramachunklimit;

import net.minecraft.world.entity.Entity;

public final class ChunkRangeHelper {
    private ChunkRangeHelper() {
    }

    /**
     * Returns the inclusive minimum chunk coordinate along one axis for a window of {@code gridSize} chunks.
     * Odd sizes center on the player's chunk; even sizes bias toward the half of the chunk the player stands in.
     */
    public static int axisMin(double blockCoord, int gridSize) {
        int size = Math.max(1, gridSize);
        int center = ((int) Math.floor(blockCoord)) >> 4;
        int half = size / 2;
        if ((size & 1) == 1) {
            return center - half;
        }
        double local = blockCoord - (center << 4);
        return local >= 8.0 ? center - (half - 1) : center - half;
    }

    /**
     * Returns the inclusive maximum chunk coordinate along one axis for a window of {@code gridSize} chunks.
     */
    public static int axisMax(double blockCoord, int gridSize) {
        int size = Math.max(1, gridSize);
        return axisMin(blockCoord, size) + size - 1;
    }

    /**
     * Returns whether chunk {@code (chunkX, chunkZ)} falls inside the configured region around {@code (playerX, playerZ)}.
     */
    public static boolean isChunkInRange(
            int chunkX,
            int chunkZ,
            double playerX,
            double playerZ,
            int gridSize,
            ChunkLimitConfig.RangeShape shape
    ) {
        int size = Math.max(1, gridSize);
        int minX = axisMin(playerX, size);
        int maxX = minX + size - 1;
        int minZ = axisMin(playerZ, size);
        int maxZ = minZ + size - 1;
        if (chunkX < minX || chunkX > maxX || chunkZ < minZ || chunkZ > maxZ) {
            return false;
        }
        if (shape == ChunkLimitConfig.RangeShape.SQUARE) {
            return true;
        }
        double centerX = (minX + maxX) * 0.5;
        double centerZ = (minZ + maxZ) * 0.5;
        double dx = chunkX - centerX;
        double dz = chunkZ - centerZ;
        double radius = size * 0.5;
        return dx * dx + dz * dz <= radius * radius + 1e-6;
    }

    /**
     * Returns a packed key identifying the active chunk window origin, used to detect when movement shifts the window.
     */
    public static long windowKey(double playerX, double playerZ, int gridSize) {
        int minX = axisMin(playerX, gridSize);
        int minZ = axisMin(playerZ, gridSize);
        return ((long) minX << 32) | (minZ & 0xFFFFFFFFL);
    }

    public static boolean isWithinConfiguredRange(int chunkX, int chunkZ, Entity viewer) {
        return isChunkInRange(
                chunkX,
                chunkZ,
                viewer.getX(),
                viewer.getZ(),
                ChunkLimitConfig.chunkGridSize(),
                ChunkLimitConfig.rangeShape()
        );
    }
}
