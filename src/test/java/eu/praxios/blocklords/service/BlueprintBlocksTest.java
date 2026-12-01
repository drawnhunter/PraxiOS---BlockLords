package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.BlueprintType;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Door;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.*;

class BlueprintBlocksTest {
    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void doorsHaveExactlyOneLowerAndUpperHalf() {
        var doors = BlueprintBlocks.blocks(BlueprintType.RATHAUS).stream()
                .filter(block -> block.data() instanceof Door).toList();
        assertEquals(2, doors.size());
        assertEquals(1, doors.stream().filter(block -> ((Door) block.data()).getHalf() == Bisected.Half.BOTTOM).count());
        assertEquals(1, doors.stream().filter(block -> ((Door) block.data()).getHalf() == Bisected.Half.TOP).count());
    }

    @Test
    void bedsHaveHeadAndFootAndFarmFieldIsOutside() {
        var beds = BlueprintBlocks.blocks(BlueprintType.WOHNHAUS).stream()
                .filter(block -> block.data() instanceof Bed).toList();
        assertEquals(4, beds.size());
        assertEquals(2, beds.stream().filter(block -> ((Bed) block.data()).getPart() == Bed.Part.FOOT).count());
        assertEquals(2, beds.stream().filter(block -> ((Bed) block.data()).getPart() == Bed.Part.HEAD).count());
        var farm = BlueprintBlocks.blocks(BlueprintType.FARM);
        assertTrue(farm.stream().anyMatch(block -> block.data() instanceof Bed));
        assertTrue(farm.stream().anyMatch(block -> block.data().getMaterial().name().equals("FARMLAND") && block.x() >= 6));
        assertTrue(farm.stream().noneMatch(block -> block.data().getMaterial().name().equals("FARMLAND") && block.x() < 5));
    }

    @Test
    void farmComposterIsAwayFromDoorAndBuilderChest() {
        var composter = BlueprintBlocks.blocks(BlueprintType.FARM).stream()
                .filter(block -> block.data().getMaterial().name().equals("COMPOSTER")).findFirst().orElseThrow();
        assertEquals(3, composter.x());
        assertEquals(2, composter.z());
        assertTrue(composter.x() != 2 || composter.z() != 0);
        assertTrue(composter.x() != 2 || composter.z() != 3);
    }

    @Test
    void builderHutContainsWerkerWithStableBlockData() {
        var crafter = BlueprintBlocks.blocks(BlueprintType.BAUHUETTE).stream()
                .filter(block -> block.data().getMaterial() == org.bukkit.Material.CRAFTER).findFirst().orElseThrow();
        assertEquals(2, crafter.x());
        assertEquals(1, crafter.y());
        assertEquals(2, crafter.z());
        assertEquals(org.bukkit.block.Orientation.NORTH_UP,
                ((org.bukkit.block.data.type.Crafter) crafter.data()).getOrientation());
        assertFalse(((org.bukkit.block.data.type.Crafter) crafter.data()).isCrafting());
        assertFalse(((org.bukkit.block.data.type.Crafter) crafter.data()).isTriggered());
        var rotated = (org.bukkit.block.data.type.Crafter) ConstructionService.rotateData(crafter, 90);
        assertEquals(org.bukkit.block.Orientation.EAST_UP, rotated.getOrientation());
        assertFalse(rotated.isCrafting());
        assertFalse(rotated.isTriggered());
    }

    @Test
    void mineContainsRealSmithingTable() {
        assertTrue(BlueprintBlocks.blocks(BlueprintType.MINE).stream()
                .anyMatch(block -> block.data().getMaterial().name().equals("SMITHING_TABLE")));
    }
}
