package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.BlueprintDefinition;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.BuildLocation;
import eu.praxios.blocklords.model.OffsetBlock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ChunkGeometryTest {
    @BeforeEach
    void setup() {
        MockBukkit.mock();
    }

    @AfterEach
    void close() {
        MockBukkit.unmock();
    }

    @Test
    void rotationKeepsCenterBlockInPlaceAndReturnsToOrigin() {
        BlueprintCatalog blueprints = BlueprintCatalog.legacy();
        BuildLocation original = new BuildLocation(UUID.randomUUID(), 20, 65, -30, 0);
        BuildLocation current = original;
        int[] initialPivot = ChunkGeometry.rotate(2, 2, original.rotation());

        for (int step = 0; step < 4; step++) {
            current = ChunkGeometry.rotateAroundCenter(BlueprintType.RATHAUS, current,
                    current.rotation() + 90, blueprints);
            int[] pivot = ChunkGeometry.rotate(2, 2, current.rotation());
            assertEquals(original.x() + initialPivot[0], current.x() + pivot[0]);
            assertEquals(original.z() + initialPivot[1], current.z() + pivot[1]);
            assertEquals(original.y(), current.y());
            assertEquals(original.world(), current.world());
        }
        assertEquals(original.x(), current.x());
        assertEquals(original.z(), current.z());
        assertEquals(0, Math.floorMod(current.rotation(), 360));
    }

    @Test
    void rectangularNegativeOffsetsUseAnIntegerCenterBlock() {
        BlueprintDefinition definition = new BlueprintDefinition(BlueprintType.FARM, null,
                List.of(new OffsetBlock(-3, 0, -1, null), new OffsetBlock(2, 0, 4, null)), "test");
        BlueprintCatalog blueprints = new BlueprintCatalog(Map.of(BlueprintType.FARM, definition));
        BuildLocation original = new BuildLocation(UUID.randomUUID(), -20, 64, 7, 90);

        BuildLocation rotated = ChunkGeometry.rotateAroundCenter(BlueprintType.FARM, original, 180, blueprints);

        assertEquals(new BuildLocation(original.world(), -22, 64, 7, 180), rotated);
        int[] before = ChunkGeometry.rotate(-1, 1, 90);
        int[] after = ChunkGeometry.rotate(-1, 1, 180);
        assertEquals(original.x() + before[0], rotated.x() + after[0]);
        assertEquals(original.z() + before[1], rotated.z() + after[1]);
    }
}
