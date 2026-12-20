package com.dioramachunklimit;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscoveredChunksTest {
    @Test
    void revealAroundAndContainsAnyWorkForSquareAndZoomOut() {
        DiscoveredChunks.DimensionSet set = new DiscoveredChunks.DimensionSet(null);
        assertTrue(set.revealAround(8.0, 8.0, 3, ChunkLimitConfig.RangeShape.SQUARE));
        assertEquals(9, set.size());
        assertTrue(set.contains(0, 0));
        assertTrue(set.contains(-1, 1));
        assertFalse(set.contains(2, 0));

        // Large zoomed-out texel rectangle overlapping (-1..1, -1..1)
        assertTrue(set.containsAny(-10, -10, 10, 10));
        // Disjoint rectangle completely outside bounding box
        assertFalse(set.containsAny(5, 5, 20, 20));
        // Second reveal at same spot shouldn't bump version
        int ver = set.version();
        assertFalse(set.revealAround(8.0, 8.0, 3, ChunkLimitConfig.RangeShape.SQUARE));
        assertEquals(ver, set.version());
    }

    @Test
    void saveAndLoadRoundTripPreservesChunks(@TempDir Path tempDir) {
        Path file = tempDir.resolve("minecraft_overworld.bin");
        DiscoveredChunks.DimensionSet writer = new DiscoveredChunks.DimensionSet(file);
        writer.revealAround(-24.0, 40.0, 3, ChunkLimitConfig.RangeShape.SQUARE);
        writer.saveIfDirty();

        DiscoveredChunks.DimensionSet reader = new DiscoveredChunks.DimensionSet(file);
        reader.load();
        assertEquals(9, reader.size());
        assertTrue(reader.contains(-2, 2));
        assertTrue(reader.contains(-3, 1));
        assertTrue(reader.contains(-1, 3));
        assertFalse(reader.contains(0, 0));
    }
}
