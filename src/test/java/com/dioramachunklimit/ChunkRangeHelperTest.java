package com.dioramachunklimit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkRangeHelperTest {
    @Test
    void oddSquare3x3CentersOnPlayerChunk() {
        double px = 8.0; // chunk 0
        double pz = 8.0; // chunk 0
        int count = 0;
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                boolean in = ChunkRangeHelper.isChunkInRange(cx, cz, px, pz, 3, ChunkLimitConfig.RangeShape.SQUARE);
                boolean expected = Math.abs(cx) <= 1 && Math.abs(cz) <= 1;
                assertEquals(expected, in, "chunk (" + cx + "," + cz + ")");
                if (in) {
                    count++;
                }
            }
        }
        assertEquals(9, count);
    }

    @Test
    void singleChunk1x1IncludesOnlyCurrentChunkEvenAtNegativeCoords() {
        double px = -1.2; // chunk -1
        double pz = -17.5; // chunk -2
        assertEquals(-1, ChunkRangeHelper.axisMin(px, 1));
        assertEquals(-1, ChunkRangeHelper.axisMax(px, 1));
        assertEquals(-2, ChunkRangeHelper.axisMin(pz, 1));
        assertEquals(-2, ChunkRangeHelper.axisMax(pz, 1));
        assertTrue(ChunkRangeHelper.isChunkInRange(-1, -2, px, pz, 1, ChunkLimitConfig.RangeShape.SQUARE));
        assertFalse(ChunkRangeHelper.isChunkInRange(0, -2, px, pz, 1, ChunkLimitConfig.RangeShape.SQUARE));
        assertFalse(ChunkRangeHelper.isChunkInRange(-1, -1, px, pz, 1, ChunkLimitConfig.RangeShape.SQUARE));
    }

    @Test
    void evenSquare2x2BiasesBySubChunkPosition() {
        // Near east/south half of chunk 0 -> [0, 1] x [0, 1]
        assertEquals(0, ChunkRangeHelper.axisMin(12.0, 2));
        assertEquals(1, ChunkRangeHelper.axisMax(12.0, 2));
        // Near west/north half of chunk 0 -> [-1, 0] x [-1, 0]
        assertEquals(-1, ChunkRangeHelper.axisMin(3.0, 2));
        assertEquals(0, ChunkRangeHelper.axisMax(3.0, 2));

        // Negative coordinates: -2.0 is localX = 14.0 in chunk -1 -> [-1, 0]
        assertEquals(-1, ChunkRangeHelper.axisMin(-2.0, 2));
        assertEquals(0, ChunkRangeHelper.axisMax(-2.0, 2));
        // Negative coordinates: -14.0 is localX = 2.0 in chunk -1 -> [-2, -1]
        assertEquals(-2, ChunkRangeHelper.axisMin(-14.0, 2));
        assertEquals(-1, ChunkRangeHelper.axisMax(-14.0, 2));
    }

    @Test
    void circle5x5ExcludesFourCorners() {
        double px = 8.0;
        double pz = 8.0;
        int count = 0;
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                if (ChunkRangeHelper.isChunkInRange(cx, cz, px, pz, 5, ChunkLimitConfig.RangeShape.CIRCLE)) {
                    count++;
                }
            }
        }
        // 5x5 square (25) minus 4 corners (±2, ±2) = 21 chunks
        assertEquals(21, count);
        assertFalse(ChunkRangeHelper.isChunkInRange(2, 2, px, pz, 5, ChunkLimitConfig.RangeShape.CIRCLE));
        assertTrue(ChunkRangeHelper.isChunkInRange(2, 1, px, pz, 5, ChunkLimitConfig.RangeShape.CIRCLE));
    }

    @Test
    void windowKeyDetectsChunkCrossingAndEvenMidpointCrossing() {
        long k1 = ChunkRangeHelper.windowKey(8.0, 8.0, 3);
        long k2 = ChunkRangeHelper.windowKey(15.9, 8.0, 3);
        long k3 = ChunkRangeHelper.windowKey(16.1, 8.0, 3);
        assertEquals(k1, k2);
        assertNotEquals(k1, k3);

        long evenLow = ChunkRangeHelper.windowKey(4.0, 4.0, 4);
        long evenHigh = ChunkRangeHelper.windowKey(12.0, 4.0, 4);
        assertNotEquals(evenLow, evenHigh);
    }
}
