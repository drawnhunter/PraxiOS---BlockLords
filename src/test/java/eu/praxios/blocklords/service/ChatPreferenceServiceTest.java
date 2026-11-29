package eu.praxios.blocklords.service;

import eu.praxios.blocklords.command.ChatCommand;
import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.ChatPreferenceRepository;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.ui.ActionMenuHolder;
import eu.praxios.blocklords.ui.UiAction;
import eu.praxios.blocklords.ui.UiService;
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
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ChatPreferenceServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private PluginMock plugin;
    private TaskRunner tasks;
    private Database database;
    private VillageService villages;
    private ChatPreferenceRepository repository;
    private ChatPreferenceService chat;
    private BlockLordsConfig settings;
    private PlayerMock owner;
    private PlayerMock target;
    private PlayerMock guest;
    private Village owned;
    private Village main;
    private Village guestOne;
    private Village guestTwo;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("chat-preferences.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        World world = server.addSimpleWorld("world");
        owner = server.addPlayer();
        target = server.addPlayer();
        guest = server.addPlayer();
        VillageRepository villageRepository = new VillageRepository(database);
        owned = villageRepository.createVillage("Eigenes Dorf", owner.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 5), 4, 20, false, 21);
        main = villageRepository.createVillage("Hauptdorf", UUID.randomUUID(),
                new ClaimRegion(world.getUID(), 200, 64, 0, 5), 4, 20, false, 21);
        guestOne = villageRepository.createVillage("Gast Eins", UUID.randomUUID(),
                new ClaimRegion(world.getUID(), 400, 64, 0, 5), 4, 20, false, 21);
        guestTwo = villageRepository.createVillage("Gast Zwei", UUID.randomUUID(),
                new ClaimRegion(world.getUID(), 600, 64, 0, 5), 4, 20, false, 21);
        join(main, target, Role.BUERGER);
        join(guestOne, target, Role.ASYL);
        join(guestOne, guest, Role.ASYL);
        join(guestTwo, guest, Role.ASYL);
        villages = new VillageService(villageRepository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        repository = new ChatPreferenceRepository(database);
        chat = new ChatPreferenceService(plugin, repository, villages, tasks);
        chat.loadInitial();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        settings = new BlockLordsConfig(yaml);
    }

    @AfterEach
    void close() throws Exception {
        tasks.close();
        database.close();
        MockBukkit.unmock();
    }

    @Test
    void automaticSelectionUsesOwnershipThenMainAndOnlyUnambiguousAsylum() throws Exception {
        assertEquals("Eigenes Dorf", chat.context(owner.getUniqueId()).orElseThrow().village().name());
        assertEquals(Role.LANDHERR, chat.context(owner.getUniqueId()).orElseThrow().role());
        assertEquals("Hauptdorf", chat.context(target.getUniqueId()).orElseThrow().village().name());
        assertTrue(chat.context(guest.getUniqueId()).isEmpty());

        PlayerMock onlyGuest = server.addPlayer();
        join(guestOne, onlyGuest, Role.ASYL);
        villages.loadInitial();
        assertEquals("Gast Eins", chat.context(onlyGuest.getUniqueId()).orElseThrow().village().name());
    }

    @Test
    void realMenuSelectionPersistsAcrossReopenAndCanReset() throws Exception {
        UiService ui = ui();
        ui.openChatPreferences(guest);
        UiAction choice = action(guest, "Gast Zwei");
        assertNotNull(choice);
        choice.action().run();
        await(() -> chat.context(guest.getUniqueId()).map(context -> context.village().id() == guestTwo.id()).orElse(false));
        assertTrue(chat.hasExplicitSelection(guest.getUniqueId()));

        ChatPreferenceService reopened = new ChatPreferenceService(plugin, repository, villages, tasks);
        reopened.loadInitial();
        assertEquals(guestTwo.id(), reopened.context(guest.getUniqueId()).orElseThrow().village().id());
        assertNotNull(action(guest, "Automatisch wählen"));

        new ChatCommand(reopened, ui).handle(guest, new String[]{"chat", "auto"});
        await(() -> !reopened.hasExplicitSelection(guest.getUniqueId()));
        assertTrue(reopened.context(guest.getUniqueId()).isEmpty());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void commandSelectionRejectsForeignVillagesAndRestoresMainFallback() throws Exception {
        ChatCommand command = new ChatCommand(chat, ui());
        command.handle(target, new String[]{"chat", Long.toString(guestOne.id())});
        await(() -> chat.context(target.getUniqueId()).map(context -> context.village().id() == guestOne.id()).orElse(false));
        assertTrue(chat.hasExplicitSelection(target.getUniqueId()));

        command.handle(target, new String[]{"chat", Long.toString(owned.id())});
        command.handle(target, new String[]{"chat", "999999"});
        assertEquals(guestOne.id(), chat.context(target.getUniqueId()).orElseThrow().village().id());
        assertEquals(1, repository.findAll().size());

        command.handle(target, new String[]{"chat", "auto"});
        await(() -> !chat.hasExplicitSelection(target.getUniqueId()));
        assertEquals(main.id(), chat.context(target.getUniqueId()).orElseThrow().village().id());
    }

    @Test
    void membershipLossAndRoleChangesNeverShowStaleContext() throws Exception {
        chat.select(target, guestOne.id(), () -> { });
        await(() -> chat.context(target.getUniqueId()).map(context -> context.village().id() == guestOne.id()).orElse(false));

        remove(guestOne, target);
        villages.loadInitial();
        assertEquals(main.id(), chat.context(target.getUniqueId()).orElseThrow().village().id());

        setRole(main, target, Role.GEFOLGSMANN);
        villages.loadInitial();
        assertEquals(Role.GEFOLGSMANN, chat.context(target.getUniqueId()).orElseThrow().role());

        remove(main, target);
        villages.loadInitial();
        assertTrue(chat.context(target.getUniqueId()).isEmpty());
        assertEquals(1, repository.findAll().size());
    }

    private UiService ui() {
        return new UiService(() -> settings, villages, null, null, tasks,
                null, null, null, null, null, null, null, null, null, null, chat);
    }

    private UiAction action(PlayerMock player, String name) {
        var top = player.getOpenInventory().getTopInventory();
        if (top == null || !(top.getHolder() instanceof ActionMenuHolder holder)) return null;
        return holder.actions().stream().filter(action -> action.name().startsWith(name)).findFirst().orElse(null);
    }

    private void join(Village village, PlayerMock player, Role role) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO members(village_id, player_uuid, role, joined_at) VALUES (?, ?, ?, 1)")) {
                statement.setLong(1, village.id());
                statement.setString(2, player.getUniqueId().toString());
                statement.setString(3, role.name());
                statement.executeUpdate();
            }
            return null;
        });
    }

    private void setRole(Village village, PlayerMock player, Role role) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE members SET role=? WHERE village_id=? AND player_uuid=?")) {
                statement.setString(1, role.name());
                statement.setLong(2, village.id());
                statement.setString(3, player.getUniqueId().toString());
                statement.executeUpdate();
            }
            return null;
        });
    }

    private void remove(Village village, PlayerMock player) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM members WHERE village_id=? AND player_uuid=?")) {
                statement.setLong(1, village.id());
                statement.setString(2, player.getUniqueId().toString());
                statement.executeUpdate();
            }
            return null;
        });
    }

    private void await(CheckedCondition condition) throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            server.getScheduler().performTicks(1);
            if (condition.getAsBoolean()) return;
            Thread.sleep(25);
        }
        fail("Chat-Dorf-Auswahl wurde nicht abgeschlossen");
    }

    private interface CheckedCondition {
        boolean getAsBoolean() throws Exception;
    }
}
