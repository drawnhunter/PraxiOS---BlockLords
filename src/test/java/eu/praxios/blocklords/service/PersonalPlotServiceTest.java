package eu.praxios.blocklords.service;

import eu.praxios.blocklords.command.PlotCommand;
import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.PersonalPlot;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.AuditRepository;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.MemberRepository;
import eu.praxios.blocklords.repository.OwnershipRepository;
import eu.praxios.blocklords.repository.PersonalPlotRepository;
import eu.praxios.blocklords.repository.StorageRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.ui.ActionMenuHolder;
import eu.praxios.blocklords.ui.UiAction;
import eu.praxios.blocklords.ui.UiService;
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
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PersonalPlotServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private TaskRunner tasks;
    private Database database;
    private VillageRepository villageRepository;
    private VillageService villages;
    private MemberRepository members;
    private PersonalPlotRepository repository;
    private PersonalPlotService plots;
    private ProtectionService protection;
    private BlockLordsConfig settings;
    private UiService ui;
    private PlayerMock owner;
    private PlayerMock member;
    private PlayerMock outsider;
    private Village village;
    private ChunkKey chunk;
    private Location location;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("personal-plots.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        World world = server.addSimpleWorld("world");
        owner = server.addPlayer();
        member = server.addPlayer();
        outsider = server.addPlayer();
        villageRepository = new VillageRepository(database);
        village = villageRepository.createVillage("Privatdorf", owner.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 48), 4, 20, false, 21);
        members = new MemberRepository(database);
        join(member, Role.BUERGER);
        villages = new VillageService(villageRepository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        settings = new BlockLordsConfig(yaml);
        AuditService audit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("test"), () -> settings));
        repository = new PersonalPlotRepository(database);
        plots = new PersonalPlotService(plugin, repository, villages, tasks, audit, () -> settings);
        protection = new ProtectionService(villages, audit, () -> settings);
        ui = new UiService(() -> settings, villages, null, null, tasks,
                null, null, null, null, null, null, null, null, null, null, null, plots);
        chunk = ChunkKey.of(world.getUID(), 48, 0);
        location = new Location(world, 48, 64, 0);
    }

    @AfterEach
    void close() throws Exception {
        tasks.close();
        database.close();
        MockBukkit.unmock();
    }

    @Test
    void ownerCanUsePrivateChunkButOthersCannot() throws Exception {
        PersonalPlot plot = assign();
        assertEquals(PersonalPlot.Status.ASSIGNED, plot.status());
        assertTrue(protection.canBuild(member, location));
        assertTrue(protection.canInteract(member, location));
        assertTrue(protection.canOpenContainer(member, location));
        assertFalse(protection.canBuild(owner, location));
        assertFalse(protection.canOpenContainer(owner, location));
        assertFalse(protection.canBuild(outsider, location));
        assertTrue(protection.isProtected(location));
        assertFalse(protection.sameZone(location, new Location(location.getWorld(), 16, 64, 0)));
    }

    @Test
    void leaveStartsReadOnlyGraceAndRejoinRestoresOwnership() throws Exception {
        PersonalPlot plot = assign();
        members.remove(village.id(), member.getUniqueId());
        villages.refresh();
        await(() -> villages.personalPlot(plot.id()).map(PersonalPlot::status)
                .orElse(PersonalPlot.Status.RELEASED) == PersonalPlot.Status.FORMER);
        assertFalse(protection.canBuild(member, location));
        assertTrue(protection.canInteract(member, location));
        assertTrue(protection.canOpenContainer(member, location));

        var invitation = members.invite(village.id(), member.getUniqueId(), owner.getUniqueId(), Role.BUERGER, 2_000L);
        members.accept(invitation.id(), member.getUniqueId(), 3_000L);
        villages.refresh();
        await(() -> villages.personalPlot(plot.id()).map(PersonalPlot::status)
                .orElse(PersonalPlot.Status.RELEASED) == PersonalPlot.Status.ASSIGNED);
        assertTrue(protection.canBuild(member, location));
        assertNull(repository.findById(plot.id()).orElseThrow().membershipEndedAt());
    }

    @Test
    void releaseNeedsDeadlineAndNeverDeletesOwnership() throws Exception {
        PersonalPlot plot = assign();
        new OwnershipRepository(database).recordPlacements(List.of(
                new OwnershipRepository.BlockPosition(location.getWorld().getUID(), location.getBlockX(), 64, 0)), member.getUniqueId());

        plots.release(owner, plot.id(), false, () -> { });
        assertEquals(PersonalPlot.Status.ASSIGNED, repository.findById(plot.id()).orElseThrow().status());
        plots.release(owner, plot.id(), true, () -> { });
        await(() -> villages.personalPlot(plot.id()).map(PersonalPlot::status)
                .orElse(PersonalPlot.Status.RELEASED) == PersonalPlot.Status.FORMER);
        assertFalse(protection.canBuild(member, location));
        assertTrue(protection.canOpenContainer(member, location));

        plots.release(owner, plot.id(), true, () -> { });
        settleDatabase();
        assertEquals(PersonalPlot.Status.FORMER, repository.findById(plot.id()).orElseThrow().status());
        expire(plot.id());
        plots.release(owner, plot.id(), true, () -> { });
        await(() -> villages.personalPlot(plot.id()).isEmpty());
        assertEquals(PersonalPlot.Status.RELEASED, repository.findById(plot.id()).orElseThrow().status());
        assertEquals(1, ownershipCount());
        assertFalse(protection.canOpenContainer(member, location));
    }

    @Test
    void assignmentRejectsBellForeignOwnershipAndBuildings() throws Exception {
        owner.teleport(new Location(location.getWorld(), 0, 64, 0));
        new PlotCommand(plots, villages, ui).handle(owner,
                new String[]{"plot", "assign", member.getName(), "confirm"});
        settleDatabase();
        assertTrue(repository.findRetained().isEmpty());

        new OwnershipRepository(database).recordPlacements(List.of(
                new OwnershipRepository.BlockPosition(location.getWorld().getUID(), 16, 64, 0)), UUID.randomUUID());
        owner.teleport(new Location(location.getWorld(), 16, 64, 0));
        new PlotCommand(plots, villages, ui).handle(owner,
                new String[]{"plot", "assign", member.getName(), "confirm"});
        settleDatabase();
        assertTrue(repository.findRetained().isEmpty());

        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO buildings(village_id, type, level, world_uuid, x, y, z, rotation, created_at) "
                            + "VALUES (?, 'WOHNHAUS', 1, ?, 32, 64, 0, 0, 1)")) {
                statement.setLong(1, village.id());
                statement.setString(2, location.getWorld().getUID().toString());
                statement.executeUpdate();
            }
            return null;
        });
        owner.teleport(new Location(location.getWorld(), 32, 64, 0));
        new PlotCommand(plots, villages, ui).handle(owner,
                new String[]{"plot", "assign", member.getName(), "confirm"});
        settleDatabase();
        assertTrue(repository.findRetained().isEmpty());
    }

    @Test
    void landlordMenuUsesRealReleaseConfirmation() throws Exception {
        PersonalPlot plot = assign();
        ui.openPersonalPlots(owner, village);
        UiAction entry = action("#" + plot.id());
        assertNotNull(entry);
        entry.action().run();
        UiAction confirm = action("Bestätigen");
        assertNotNull(confirm);
        confirm.action().run();
        await(() -> repository.findById(plot.id()).orElseThrow().status() == PersonalPlot.Status.FORMER);
        assertNotNull(plots.status(repository.findById(plot.id()).orElseThrow()));
    }

    @Test
    void disbandWithRetainedPlotIsRejectedWithoutDeletingAnything() throws Exception {
        PersonalPlot plot = assign();
        assertThrows(IllegalStateException.class, () -> villageRepository.disband(village.id()));
        assertTrue(villageRepository.findById(village.id()).isPresent());
        assertEquals(PersonalPlot.Status.ASSIGNED, repository.findById(plot.id()).orElseThrow().status());
        assertTrue(villages.contains(village.id(), location.getWorld().getUID(), location.getX(), location.getZ()));
    }

    @Test
    void fawePreviewCannotCrossAnotherPlayersPersonalPlot() throws Exception {
        assign();
        AuditService audit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("test"), () -> settings));
        StorageService storage = new StorageService(() -> settings, new StorageRepository(database),
                new eu.praxios.blocklords.repository.ConstructionRepository(database), tasks, audit, villages);
        ConstructionService construction = new ConstructionService(
                new eu.praxios.blocklords.repository.ConstructionRepository(database), villageRepository, villages,
                storage, new StorageRepository(database), null, tasks, audit);

        assertFalse(construction.previewAt(owner, village, eu.praxios.blocklords.model.BlueprintType.RATHAUS,
                new eu.praxios.blocklords.model.BuildLocation(location.getWorld().getUID(), 48, 65, 0, 0)));
        assertEquals(1, repository.findRetained().size());
    }

    private PersonalPlot assign() throws Exception {
        owner.teleport(location);
        new PlotCommand(plots, villages, ui).handle(owner,
                new String[]{"plot", "assign", member.getName(), "confirm"});
        await(() -> plots.at(location).isPresent());
        return plots.at(location).orElseThrow();
    }

    private UiAction action(String name) {
        var top = owner.getOpenInventory().getTopInventory();
        if (top == null || !(top.getHolder() instanceof ActionMenuHolder holder)) return null;
        return holder.actions().stream().filter(action -> action.name().startsWith(name)).findFirst().orElse(null);
    }

    private void join(PlayerMock player, Role role) throws Exception {
        var invitation = members.invite(village.id(), player.getUniqueId(), owner.getUniqueId(), role, 1_000L);
        members.accept(invitation.id(), player.getUniqueId(), 1_100L);
    }

    private void expire(long plotId) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE personal_plots SET membership_ended_at=? WHERE id=?")) {
                statement.setLong(1, System.currentTimeMillis() - settings.formerAccessMillis() - 1_000L);
                statement.setLong(2, plotId);
                statement.executeUpdate();
            }
            return null;
        });
        villages.loadInitial();
    }

    private int ownershipCount() throws Exception {
        return database.read(connection -> {
            try (var statement = connection.prepareStatement("SELECT COUNT(*) FROM block_ownership");
                 var result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        });
    }

    private void settleDatabase() throws Exception {
        for (int pass = 0; pass < 2; pass++) {
            final boolean[] done = {false};
            tasks.database(() -> null, ignored -> done[0] = true, error -> { throw new AssertionError(error); });
            await(() -> done[0]);
        }
    }

    private void await(CheckedCondition condition) throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            server.getScheduler().performTicks(1);
            if (condition.getAsBoolean()) return;
            Thread.sleep(25);
        }
        fail("Parzellenaktion wurde nicht abgeschlossen");
    }

    private interface CheckedCondition {
        boolean getAsBoolean() throws Exception;
    }
}
