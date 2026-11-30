package eu.praxios.blocklords.listener;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.ChatPreferenceRepository;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.service.ChatPreferenceService;
import eu.praxios.blocklords.service.TaskRunner;
import eu.praxios.blocklords.service.VillageService;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.io.File;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ChatListenerTest {
    @TempDir Path temp;
    private ServerMock server;
    private TaskRunner tasks;
    private Database database;
    private VillageService villages;
    private Village village;
    private PlayerMock citizen;
    private BlockLordsConfig settings;
    private ChatListener listener;
    private World world;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("chat-listener.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        world = server.addSimpleWorld("world");
        citizen = server.addPlayer();
        VillageRepository repository = new VillageRepository(database);
        village = repository.createVillage("Chatburg", server.addPlayer().getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 10), 4, 20, false, 21);
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO members(village_id, player_uuid, role, joined_at) VALUES (?, ?, 'BUERGER', 1)")) {
                statement.setLong(1, village.id());
                statement.setString(2, citizen.getUniqueId().toString());
                statement.executeUpdate();
            }
            return null;
        });
        villages = new VillageService(repository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        ChatPreferenceService chat = new ChatPreferenceService(plugin, new ChatPreferenceRepository(database), villages, tasks);
        chat.loadInitial();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        settings = new BlockLordsConfig(yaml);
        listener = new ChatListener(() -> settings, chat);
    }

    @AfterEach
    void close() throws Exception {
        tasks.close();
        database.close();
        MockBukkit.unmock();
    }

    @Test
    void asyncChatEventPrependsVillageAndRoleToPreviousRenderer() {
        AsyncChatEvent event = new AsyncChatEvent(true, citizen, Set.of(), ChatRenderer.defaultRenderer(),
                Component.text("Hallo"), Component.text("Hallo"), null);
        listener.onChat(event);
        String previous = PlainTextComponentSerializer.plainText().serialize(ChatRenderer.defaultRenderer()
                .render(citizen, citizen.displayName(), Component.text("Hallo"), citizen));
        String rendered = PlainTextComponentSerializer.plainText().serialize(event.renderer()
                .render(citizen, citizen.displayName(), Component.text("Hallo"), citizen));
        assertEquals("[Chatburg][Bürger] " + previous, rendered);
    }

    @Test
    void uncoloredMessageUsesWhiteWithoutOverridingExplicitRendererColors() {
        Component rendered = listener.render(citizen, Component.text("Hallo"));
        assertNull(rendered.color());
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.WHITE, rendered.children().get(1).color());

        Component red = Component.text("Rot", net.kyori.adventure.text.format.NamedTextColor.RED);
        Component renderedRed = listener.render(citizen, red);
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.RED, renderedRed.children().get(1).color());
    }

    @Test
    void roleUsesCurrentCacheAndMovementDoesNotSelectAnotherVillage() throws Exception {
        setRole(Role.GEFOLGSMANN);
        villages.loadInitial();
        citizen.teleport(new Location(world, 100, 64, 100));
        assertEquals("[Chatburg][Gefolgsmann] Nachricht",
                PlainTextComponentSerializer.plainText().serialize(listener.render(citizen, Component.text("Nachricht"))));

        removeMembership();
        villages.loadInitial();
        Component original = Component.text("Unverändert");
        assertSame(original, listener.render(citizen, original));
    }

    @Test
    void missingOrDisabledConfigurationIsSafe() throws Exception {
        PlayerMock stranger = server.addPlayer();
        Component original = Component.text("Vanilla");
        assertSame(original, listener.render(stranger, original));

        YamlConfiguration oldConfig = new YamlConfiguration();
        oldConfig.load(new File("src/main/resources/config.yml"));
        oldConfig.set("chat", null);
        assertTrue(new BlockLordsConfig(oldConfig).chatPrefixEnabled());
        oldConfig.set("chat.prefix-enabled", false);
        BlockLordsConfig disabled = new BlockLordsConfig(oldConfig);
        ChatListener disabledListener = new ChatListener(() -> disabled,
                new ChatPreferenceService(MockBukkit.createMockPlugin(), new ChatPreferenceRepository(database), villages, tasks));
        assertSame(original, disabledListener.render(citizen, original));
    }

    private void setRole(Role role) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE members SET role=? WHERE village_id=? AND player_uuid=?")) {
                statement.setString(1, role.name());
                statement.setLong(2, village.id());
                statement.setString(3, citizen.getUniqueId().toString());
                statement.executeUpdate();
            }
            return null;
        });
    }

    private void removeMembership() throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM members WHERE village_id=? AND player_uuid=?")) {
                statement.setLong(1, village.id());
                statement.setString(2, citizen.getUniqueId().toString());
                statement.executeUpdate();
            }
            return null;
        });
    }
}
