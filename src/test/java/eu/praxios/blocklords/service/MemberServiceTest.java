package eu.praxios.blocklords.service;

import eu.praxios.blocklords.command.MemberCommand;
import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.AuditRepository;
import eu.praxios.blocklords.repository.ConstructionRepository;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.MemberRepository;
import eu.praxios.blocklords.repository.MissionRepository;
import eu.praxios.blocklords.repository.OwnershipRepository;
import eu.praxios.blocklords.repository.StorageRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.ui.ActionMenuHolder;
import eu.praxios.blocklords.ui.UiAction;
import eu.praxios.blocklords.ui.UiService;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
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
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class MemberServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private PluginMock plugin;
    private TaskRunner tasks;
    private Database database;
    private BlockLordsConfig settings;
    private VillageRepository villageRepository;
    private VillageService villages;
    private MemberRepository memberRepository;
    private MemberService members;
    private UiService ui;
    private Village village;
    private PlayerMock owner;
    private PlayerMock target;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("member-service.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        settings = new BlockLordsConfig(yaml);
        AuditService audit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("test"), () -> settings));
        var world = server.addSimpleWorld("world");
        owner = server.addPlayer();
        target = server.addPlayer();
        owner.teleport(world.getSpawnLocation());
        target.teleport(world.getSpawnLocation());
        villageRepository = new VillageRepository(database);
        village = villageRepository.createVillage("Mitgliederdorf", owner.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 48), 4, 20, false, 21);
        villages = new VillageService(villageRepository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        memberRepository = new MemberRepository(database);
        members = new MemberService(plugin, memberRepository, villages, tasks, audit);
        StorageRepository storageRepository = new StorageRepository(database);
        StorageService storage = new StorageService(() -> settings, storageRepository,
                new ConstructionRepository(database), tasks, audit, villages);
        storage.loadInitial(villages.all());
        VillageScanner scanner = new VillageScanner(plugin, () -> settings, tasks, villages);
        ui = new UiService(() -> settings, villages, null, scanner, tasks, null, storage,
                null, null, null, null, null, null, null, members);
    }

    @AfterEach
    void close() throws Exception {
        if (tasks != null) tasks.close();
        if (database != null) database.close();
        if (server != null) MockBukkit.unmock();
    }

    @Test
    void invitationAcceptanceAndMemberListUseRealPlayerActions() throws Exception {
        members.invite(owner, village, target.getUniqueId(), Role.BUERGER, () -> { });
        await(() -> !memberRepository.pendingForPlayer(target.getUniqueId()).isEmpty());
        long invitationId = memberRepository.pendingForPlayer(target.getUniqueId()).getFirst().id();
        ui.openInvitations(target);
        await(() -> action(target, "Mitgliederdorf · Bürger") != null);
        action(target, "Mitgliederdorf · Bürger").action().run();
        await(() -> action(target, "Einladung annehmen") != null);
        action(target, "Einladung annehmen").action().run();
        await(() -> villages.role(village.id(), target.getUniqueId()) == Role.BUERGER);
        assertTrue(memberRepository.pendingForPlayer(target.getUniqueId()).isEmpty());

        ui.openMembers(owner, village);
        await(() -> action(target.getName() + " · Bürger") != null);
        assertNotNull(action(target.getName() + " · Bürger"));
        assertEquals(1, villages.membersOf(village.id()).values().stream()
                .filter(role -> role == Role.BUERGER).count());

        members.accept(target, invitationId, () -> { });
        settleDatabase();
        assertEquals(Role.BUERGER, villages.role(village.id(), target.getUniqueId()));
        assertEquals(2, villages.membersOf(village.id()).size());
    }

    @Test
    void commandsResolveVillageIdInsteadOfInvitationId() throws Exception {
        PlayerMock earlierInvite = server.addPlayer();
        members.invite(owner, village, earlierInvite.getUniqueId(), Role.ASYL, () -> { });
        MemberCommand commands = new MemberCommand(members, villages, ui);
        commands.handle(owner, new String[]{"invite", target.getName(), "BURGER"});
        await(() -> memberRepository.pendingForPlayer(target.getUniqueId()).size() == 1);
        assertNotEquals(village.id(), memberRepository.pendingForPlayer(target.getUniqueId()).getFirst().id());

        commands.handle(target, new String[]{"accept", Long.toString(village.id())});
        await(() -> villages.role(village.id(), target.getUniqueId()) == Role.BUERGER);
        assertTrue(memberRepository.pendingForPlayer(target.getUniqueId()).isEmpty());

        PlayerMock declining = server.addPlayer();
        commands.handle(owner, new String[]{"invite", declining.getName(), "BUERGER"});
        await(() -> memberRepository.pendingForPlayer(declining.getUniqueId()).size() == 1);
        commands.handle(declining, new String[]{"decline", Long.toString(village.id())});
        await(() -> memberRepository.pendingForPlayer(declining.getUniqueId()).isEmpty());
        assertNull(villages.role(village.id(), declining.getUniqueId()));

        PlayerMock umlaut = server.addPlayer();
        commands.handle(owner, new String[]{"invite", umlaut.getName(), "BÜRGER"});
        await(() -> memberRepository.pendingForPlayer(umlaut.getUniqueId()).size() == 1);
        assertEquals(Role.BUERGER, memberRepository.pendingForPlayer(umlaut.getUniqueId()).getFirst().role());
    }

    @Test
    void onlyLandlordManagesAndRoleChangeNeedsConfirmation() throws Exception {
        join(target, Role.BUERGER);
        drainMessages(owner);
        drainMessages(target);
        members.changeRole(owner, village, target.getUniqueId(), Role.GEFOLGSMANN, false, () -> { });
        assertEquals(Role.BUERGER, villages.role(village.id(), target.getUniqueId()));
        assertTrue(messageContains(owner, "Bitte bestätige"));

        members.changeRole(target, village, owner.getUniqueId(), Role.ASYL, true, () -> { });
        assertEquals(Role.LANDHERR, villages.role(village.id(), owner.getUniqueId()));
        drainMessages(target);
        members.changeRole(owner, village, target.getUniqueId(), Role.GEFOLGSMANN, true, () -> { });
        await(() -> villages.role(village.id(), target.getUniqueId()) == Role.GEFOLGSMANN);
        await(() -> messageContains(target, "Deine Rolle in 'Mitgliederdorf' ist nun Gefolgsmann."));
        MissionService missions = new MissionService(() -> settings, new MissionRepository(database, villageRepository),
                villages, tasks, new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("test"), () -> settings)));
        assertTrue(missions.canManage(target, village));

        ui.openMembers(owner, village);
        await(() -> action(target.getName() + " · Gefolgsmann") != null);
        assertNotNull(action(target.getName() + " · Gefolgsmann"));
    }

    @Test
    void removalAndLeavePreserveInventoryAndPrivateData() throws Exception {
        join(target, Role.BUERGER);
        target.getInventory().addItem(new ItemStack(Material.DIAMOND, 3));
        LegacyRepository legacy = new LegacyRepository(database);
        legacy.register("Privat", target.getUniqueId(), village.region().world(), 1, 60, 1, 5, 70, 5,
                owner.getUniqueId());
        new OwnershipRepository(database).recordPlacements(java.util.List.of(
                new OwnershipRepository.BlockPosition(village.region().world(), 3, 64, 3)), target.getUniqueId());

        members.remove(owner, village, target.getUniqueId(), true, () -> { });
        await(() -> villages.role(village.id(), target.getUniqueId()) == null);
        assertEquals(3, target.getInventory().getItem(0).getAmount());
        assertEquals(1, legacy.findAll().size());
        assertEquals(1, ownershipCount());

        join(target, Role.ASYL);
        members.leave(target, village, false, () -> { });
        assertEquals(Role.ASYL, villages.role(village.id(), target.getUniqueId()));
        members.leave(target, village, true, () -> { });
        await(() -> villages.role(village.id(), target.getUniqueId()) == null);
        assertEquals(1, legacy.findAll().size());
        members.leave(owner, village, true, () -> { });
        assertEquals(Role.LANDHERR, villages.role(village.id(), owner.getUniqueId()));
    }

    @Test
    void pendingLoginHintIsBundledAndSkipsOfflinePlayer() throws Exception {
        PlayerMock otherOwner = server.addPlayer();
        Village other = villageRepository.createVillage("Anderes Dorf", otherOwner.getUniqueId(),
                new ClaimRegion(village.region().world(), 300, 64, 0, 48), 4, 20, false, 21);
        villages.addVillage(other);
        members.invite(owner, village, target.getUniqueId(), Role.BUERGER, () -> { });
        members.invite(otherOwner, other, target.getUniqueId(), Role.ASYL, () -> { });
        await(() -> memberRepository.pendingForPlayer(target.getUniqueId()).size() == 2);
        members.sendPendingHint(target);
        await(() -> messageContains(target, "2 offene Dorfeinladungen"));
        assertFalse(messageContains(target, "offene Dorfeinladungen"));

        target.disconnect();
        members.sendPendingHint(target);
        settleDatabase();
        assertFalse(messageContains(target, "offene Dorfeinladungen"));
    }

    @Test
    void villageInvitationsUsePagesWithoutOverflow() throws Exception {
        for (int index = 0; index < 10; index++) {
            members.invite(owner, village, UUID.randomUUID(), Role.ASYL, () -> { });
        }
        await(() -> memberRepository.pendingForVillage(village.id()).size() == 10);
        ui.openMembers(owner, village);
        await(() -> action("Offene Einladungen") != null);
        action("Offene Einladungen").action().run();
        await(() -> action("Weiter · Seite 2") != null);
        var firstHolder = (ActionMenuHolder) playerActions(owner).getHolder();
        assertEquals(10, firstHolder.actions().size());
        action("Weiter · Seite 2").action().run();
        await(() -> action("Zurück · Seite 1") != null);
        var secondHolder = (ActionMenuHolder) playerActions(owner).getHolder();
        assertEquals(4, secondHolder.actions().size());
        assertTrue(playerActions(owner).getSize() <= 54);
    }

    private void join(PlayerMock player, Role role) throws Exception {
        members.invite(owner, village, player.getUniqueId(), role, () -> { });
        await(() -> !memberRepository.pendingForPlayer(player.getUniqueId()).isEmpty());
        long invitationId = memberRepository.pendingForPlayer(player.getUniqueId()).getFirst().id();
        members.accept(player, invitationId, () -> { });
        await(() -> villages.role(village.id(), player.getUniqueId()) == role);
    }

    private UiAction action(String name) {
        return action(owner, name);
    }

    private UiAction action(PlayerMock player, String name) {
        var top = player.getOpenInventory().getTopInventory();
        if (top == null || !(top.getHolder() instanceof ActionMenuHolder holder)) return null;
        return holder.actions().stream().filter(action -> action.name().startsWith(name)).findFirst().orElse(null);
    }

    private org.bukkit.inventory.Inventory playerActions(PlayerMock player) {
        return player.getOpenInventory().getTopInventory();
    }

    private void drainMessages(PlayerMock player) {
        try {
            while (player.nextComponentMessage() != null) {
            }
        } catch (java.util.NoSuchElementException ignored) {
        }
    }

    private boolean messageContains(PlayerMock player, String text) {
        try {
            var message = player.nextComponentMessage();
            return message != null && PlainTextComponentSerializer.plainText().serialize(message).contains(text);
        } catch (java.util.NoSuchElementException exception) {
            return false;
        }
    }

    private int ownershipCount() throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM block_ownership")) {
                var result = statement.executeQuery();
                result.next();
                return result.getInt(1);
            }
        });
    }

    private void settleDatabase() throws Exception {
        for (int pass = 0; pass < 2; pass++) {
            AtomicLong completed = new AtomicLong();
            tasks.database(() -> null, ignored -> completed.set(1), error -> {
                throw new AssertionError(error);
            });
            await(() -> completed.get() == 1);
        }
    }

    private void await(CheckedCondition condition) throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            server.getScheduler().performTicks(1);
            if (condition.getAsBoolean()) return;
            Thread.sleep(25);
        }
        fail("Mitgliederaktion wurde nicht abgeschlossen · Rolle=" + villages.role(village.id(), target.getUniqueId()));
    }

    private interface CheckedCondition {
        boolean getAsBoolean() throws Exception;
    }
}
