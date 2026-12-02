package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.OffsetBlock;
import org.bukkit.Bukkit;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BlueprintRotationTest {
    @BeforeEach
    void setup() {
        MockBukkit.mock();
    }

    @AfterEach
    void close() {
        MockBukkit.unmock();
    }

    @Test
    void everyMockSupportedImportedStateSurvivesFourRotations() throws Exception {
        for (String state : Files.readAllLines(Path.of("src/test/resources/blueprint-blockstates.txt"))) {
            if (state.isBlank() || state.equals("minecraft:unused") || state.split("\\[", 2)[0].endsWith("_wall")) continue;
            BlockData original = Bukkit.createBlockData(state);
            BlockData rotated = original;
            for (int step = 0; step < 4; step++) {
                rotated = ConstructionService.rotateData(new OffsetBlock(0, 0, 0, rotated), 90);
            }
            assertEquals(original, rotated, state);
        }
    }

    @Test
    void axesAndConnectionsRotateWithoutOverwritingUnreadValues() {
        assertEquals("minecraft:oak_log[axis=z]", rotate("minecraft:oak_log[axis=x]", 90).getAsString());
        assertEquals("minecraft:oak_log[axis=x]", rotate("minecraft:oak_log[axis=z]", 90).getAsString());
        assertEquals("minecraft:oak_log[axis=y]", rotate("minecraft:oak_log[axis=y]", 90).getAsString());

        var fence = (org.bukkit.block.data.type.Fence) rotate(
                "minecraft:oak_fence[east=false,north=true,south=false,waterlogged=false,west=false]", 90);
        assertFalse(fence.hasFace(BlockFace.NORTH));
        assertTrue(fence.hasFace(BlockFace.EAST));
        assertFalse(fence.hasFace(BlockFace.SOUTH));
        assertFalse(fence.hasFace(BlockFace.WEST));

        Map<BlockFace, org.bukkit.block.data.type.Wall.Height> heights = new EnumMap<>(BlockFace.class);
        heights.put(BlockFace.NORTH, org.bukkit.block.data.type.Wall.Height.LOW);
        heights.put(BlockFace.EAST, org.bukkit.block.data.type.Wall.Height.NONE);
        heights.put(BlockFace.SOUTH, org.bukkit.block.data.type.Wall.Height.TALL);
        heights.put(BlockFace.WEST, org.bukkit.block.data.type.Wall.Height.NONE);
        var wall = (org.bukkit.block.data.type.Wall) ConstructionService.rotateData(
                new OffsetBlock(0, 0, 0, wall(heights)), 90);
        assertEquals(org.bukkit.block.data.type.Wall.Height.NONE, wall.getHeight(BlockFace.NORTH));
        assertEquals(org.bukkit.block.data.type.Wall.Height.LOW, wall.getHeight(BlockFace.EAST));
        assertEquals(org.bukkit.block.data.type.Wall.Height.NONE, wall.getHeight(BlockFace.SOUTH));
        assertEquals(org.bukkit.block.data.type.Wall.Height.TALL, wall.getHeight(BlockFace.WEST));
        assertTrue(wall.isUp());
    }

    @Test
    void doorsBedsStairsAndCrafterKeepTheirSemantics() {
        var door = (org.bukkit.block.data.type.Door) rotate(
                "minecraft:oak_door[facing=south,half=lower,hinge=right,open=true,powered=false]", 90);
        assertEquals(BlockFace.WEST, door.getFacing());
        assertTrue(door.isOpen());
        assertEquals(org.bukkit.block.data.type.Door.Hinge.RIGHT, door.getHinge());

        var bed = (org.bukkit.block.data.type.Bed) rotate(
                "minecraft:red_bed[facing=west,occupied=false,part=head]", 90);
        assertEquals(BlockFace.NORTH, bed.getFacing());
        assertEquals(org.bukkit.block.data.type.Bed.Part.HEAD, bed.getPart());

        var stairs = (org.bukkit.block.data.type.Stairs) rotate(
                "minecraft:oak_stairs[facing=north,half=bottom,shape=inner_left,waterlogged=false]", 90);
        assertEquals(BlockFace.EAST, stairs.getFacing());
        assertEquals(org.bukkit.block.data.type.Stairs.Shape.INNER_LEFT, stairs.getShape());

        var crafter = (org.bukkit.block.data.type.Crafter) rotate(
                "minecraft:crafter[crafting=false,orientation=west_up,triggered=false]", 90);
        assertEquals(org.bukkit.block.Orientation.NORTH_UP, crafter.getOrientation());
    }

    private BlockData rotate(String state, int degrees) {
        return ConstructionService.rotateData(new OffsetBlock(0, 0, 0, Bukkit.createBlockData(state)), degrees);
    }

    private org.bukkit.block.data.type.Wall wall(Map<BlockFace, org.bukkit.block.data.type.Wall.Height> heights) {
        Map<BlockFace, org.bukkit.block.data.type.Wall.Height> state = new EnumMap<>(BlockFace.class);
        state.putAll(heights);
        boolean[] up = {true};
        return (org.bukkit.block.data.type.Wall) Proxy.newProxyInstance(
                org.bukkit.block.data.type.Wall.class.getClassLoader(),
                new Class<?>[]{org.bukkit.block.data.type.Wall.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "clone" -> wall(state);
                    case "getHeight" -> state.get((BlockFace) args[0]);
                    case "setHeight" -> {
                        state.put((BlockFace) args[0], (org.bukkit.block.data.type.Wall.Height) args[1]);
                        yield null;
                    }
                    case "isUp" -> up[0];
                    case "setUp" -> {
                        up[0] = (boolean) args[0];
                        yield null;
                    }
                    case "getMaterial" -> org.bukkit.Material.COBBLESTONE_WALL;
                    case "getAsString" -> "wall" + state;
                    case "toString" -> "wall" + state;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.toString());
                });
    }
}
