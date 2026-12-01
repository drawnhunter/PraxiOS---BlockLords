package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.BlockLink;
import eu.praxios.blocklords.model.ConstructionBlock;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.BlockDisplay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.plugin.PluginMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.File;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ConstructionGuideServiceTest {
    private WorldMock world;
    private ConstructionGuideService guides;

    @BeforeEach
    void setup() throws Exception {
        var server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        world = server.addSimpleWorld("world");
        world.loadChunk(0, 0);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        BlockLordsConfig settings = new BlockLordsConfig(yaml);
        guides = new ConstructionGuideService(plugin, () -> settings);
    }

    @AfterEach
    void close() {
        guides.clearAll();
        MockBukkit.unmock();
    }

    @Test
    void guideDoesNotDuplicateAndRespawnsAfterChunkLoad() {
        UUID worldId = world.getUID();
        ConstructionBlock block = new ConstructionBlock(0, new BlockLink(worldId, 0, 65, 0),
                Bukkit.createBlockData(Material.COBBLESTONE), ConstructionBlock.State.OPEN, null, null, false);

        guides.show(7, List.of(block));
        assertEquals(1, guides.count(7));
        BlockDisplay display = world.getEntitiesByClass(BlockDisplay.class).iterator().next();
        assertFalse(display.isPersistent());
        assertTrue(display.isInvulnerable());
        assertFalse(display.hasGravity());
        assertEquals(block.data(), display.getBlock());

        guides.show(7, List.of(block));
        assertEquals(1, guides.count(7));
        var chunk = world.getChunkAt(0, 0);
        guides.onChunkUnload(chunk);
        assertEquals(0, world.getEntitiesByClass(BlockDisplay.class).size());
        assertEquals(1, guides.count(7));

        guides.onChunkLoad(chunk);
        assertEquals(1, guides.count(7));
        assertEquals(1, world.getEntitiesByClass(BlockDisplay.class).size());
        guides.clear(7);
        assertEquals(0, guides.count(7));
        assertTrue(world.getEntitiesByClass(BlockDisplay.class).isEmpty());
    }
}
