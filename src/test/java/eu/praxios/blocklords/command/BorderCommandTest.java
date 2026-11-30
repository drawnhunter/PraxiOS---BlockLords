package eu.praxios.blocklords.command;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.service.ChunkBorderService;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class BorderCommandTest {
    private ServerMock server;
    private PlayerMock player;
    private BlockLordsConfig settings;
    private ChunkBorderService borders;
    private BorderCommand command;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        player = server.addPlayer();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        settings = new BlockLordsConfig(yaml);
        borders = new ChunkBorderService(plugin, null, () -> settings);
        command = new BorderCommand(borders, () -> settings);
    }

    @AfterEach
    void close() {
        MockBukkit.unmock();
    }

    @Test
    void playerCanHideAndRestorePersonalBorders() {
        assertFalse(borders.enabledFor(player));
        command.handle(player);
        assertTrue(borders.enabledFor(player));
        command.handle(player);
        assertFalse(borders.enabledFor(player));
    }

    @Test
    void globalConfigurationDisablesRenderingAndCommand() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("chunks.borders.enabled", false);
        BlockLordsConfig disabled = new BlockLordsConfig(yaml);
        ChunkBorderService disabledBorders = new ChunkBorderService(MockBukkit.createMockPlugin(), null, () -> disabled);

        new BorderCommand(disabledBorders, () -> disabled).handle(player);

        assertFalse(disabledBorders.enabledFor(player));
    }

    @Test
    void consoleCannotTogglePersonalVisibility() {
        assertDoesNotThrow(() -> command.handle(server.getConsoleSender()));
        assertFalse(borders.enabledFor(player));
    }
}
