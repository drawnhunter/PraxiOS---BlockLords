package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.service.ChunkBorderGeometry.BorderSegment;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ChunkBorderGeometryTest {
    private final UUID world = UUID.randomUUID();
    private final Map<ChunkKey, Long> owners = new HashMap<>();

    @Test
    void singleChunkHasFourOuterBorders() {
        ChunkKey center = new ChunkKey(world, 0, 0);
        owners.put(center, 1L);

        List<BorderSegment> result = nearby(center, 8, 8, 20);

        assertEquals(4, result.size());
        assertTrue(result.contains(new BorderSegment(0, 0, 0, 16)));
        assertTrue(result.contains(new BorderSegment(16, 0, 16, 16)));
        assertTrue(result.contains(new BorderSegment(0, 0, 16, 0)));
        assertTrue(result.contains(new BorderSegment(0, 16, 16, 16)));
    }

    @Test
    void internalEdgeBetweenSameVillageChunksIsAbsent() {
        ChunkKey center = new ChunkKey(world, 0, 0);
        owners.put(center, 1L);
        owners.put(center.relative(1, 0), 1L);

        List<BorderSegment> result = nearby(center, 8, 8, 12);

        assertFalse(result.contains(new BorderSegment(16, 0, 16, 16)));
        assertTrue(result.contains(new BorderSegment(0, 0, 0, 16)));
    }

    @Test
    void negativeChunkCoordinatesUseCorrectBlockBounds() {
        ChunkKey center = ChunkKey.of(world, -1, -1);
        owners.put(center, 1L);

        List<BorderSegment> result = nearby(center, -8, -8, 20);

        assertEquals(4, result.size());
        assertTrue(result.contains(new BorderSegment(-16, -16, 0, -16)));
        assertTrue(result.contains(new BorderSegment(-16, 0, 0, 0)));
        assertTrue(result.contains(new BorderSegment(-16, -16, -16, 0)));
        assertTrue(result.contains(new BorderSegment(0, -16, 0, 0)));
    }

    @Test
    void distanceFilterRemovesAllFarSegments() {
        ChunkKey center = new ChunkKey(world, 0, 0);
        owners.put(center, 1L);
        assertTrue(nearby(center, 8, 8, 4).isEmpty());
    }

    @Test
    void borderBetweenTwoVillagesIsNotDuplicated() {
        ChunkKey center = new ChunkKey(world, 0, 0);
        owners.put(center, 1L);
        owners.put(center.relative(1, 0), 2L);

        List<BorderSegment> result = nearby(center, 16, 8, 12);
        BorderSegment shared = new BorderSegment(16, 0, 16, 16);

        assertEquals(1, result.stream().filter(shared::equals).count());
    }

    @Test
    void nearestSegmentIsFirst() {
        ChunkKey center = new ChunkKey(world, 0, 0);
        owners.put(center, 1L);

        List<BorderSegment> result = nearby(center, -2, 8, 12);

        assertEquals(new BorderSegment(0, 0, 0, 16), result.getFirst());
    }

    private List<BorderSegment> nearby(ChunkKey center, double x, double z, double distance) {
        return ChunkBorderGeometry.nearby(center, x, z, distance, owners::get);
    }
}
