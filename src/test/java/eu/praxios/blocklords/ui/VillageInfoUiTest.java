package eu.praxios.blocklords.ui;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.*;
import eu.praxios.blocklords.service.*;
import org.bukkit.Location;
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
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class VillageInfoUiTest {
    @TempDir Path temp;
    private ServerMock server;
    private TaskRunner tasks;
    private Database database;
    private VillageScanner scanner;
    private ChunkBorderService borders;
    private VillageService villages;
    private ConstructionService construction;
    private ResidentService residents;
    private ResidentRepository residentRepository;
    private WorkerService workers;
    private WorkerRepository workerRepository;
    private BuilderService builderService;
    private Village village;
    private PlayerMock player;
    private UiService ui;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("village-info-ui.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        BlockLordsConfig settings = new BlockLordsConfig(yaml);
        AuditService audit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("test"), () -> settings));

        player = server.addPlayer();
        player.teleport(new Location(server.addSimpleWorld("world"), 0, 65, 0));
        VillageRepository villageRepository = new VillageRepository(database);
        village = villageRepository.createVillage("Infodorf", player.getUniqueId(),
                new ClaimRegion(player.getWorld().getUID(), 0, 64, 0, 48), 4, 20, false, 21);
        villages = new VillageService(villageRepository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        scanner = new VillageScanner(plugin, () -> settings, tasks, villages);
        scanner.request(village, ignored -> { });
        await(() -> scanner.fresh(village).isPresent());

        StorageRepository storageRepository = new StorageRepository(database);
        StorageService storage = new StorageService(() -> settings, storageRepository,
                new ConstructionRepository(database), tasks, audit, villages);
        storage.loadInitial(villages.all());
        this.construction = new ConstructionService(new ConstructionRepository(database), villageRepository,
                villages, storage, storageRepository, null, tasks, audit);
        this.construction.loadInitial(villages.all());
        residentRepository = new ResidentRepository(database);
        residents = new ResidentService(plugin, () -> settings, residentRepository, villages, tasks, audit, scanner);
        residents.loadInitial(villages.all());
        workerRepository = new WorkerRepository(database);
        workers = new WorkerService(workerRepository, storageRepository, this.construction,
                villages, residents, tasks, audit, () -> settings);
        workers.loadInitial(villages.all());
        borders = new ChunkBorderService(plugin, villages, () -> settings);
        ui = new UiService(() -> settings, villages, null, scanner, tasks, this.construction, storage, workers, null,
                residents, null, null, null, null, null, null, null, borders);
        builderService = new BuilderService(plugin, () -> settings, new BuilderAssignmentRepository(database),
                new BuilderWorkplaceRepository(database), workers, residents, this.construction, null,
                villages, audit, tasks);
        builderService.loadInitial();
        ui.setBuilderService(builderService);
    }

    @AfterEach
    void close() throws Exception {
        if (builderService != null) builderService.close();
        if (scanner != null) scanner.close();
        if (tasks != null) tasks.close();
        if (database != null) database.close();
        if (server != null) MockBukkit.unmock();
    }

    @Test
    void rootHasNoMapOrDuplicateScanAndInfoHasWorkingBorderToggle() {
        ui.openVillage(player, village);
        assertNull(action("Chunk-Karte"));
        assertNull(action("Dorf vermessen"));

        action("Dorf Infos").action().run();
        assertNotNull(action("Dorf vermessen"));
        UiAction show = action("Dorfgrenze anzeigen");
        assertNotNull(show);
        assertFalse(borders.enabledFor(player));

        show.action().run();
        assertTrue(borders.enabledFor(player));
        UiAction hide = action("Dorfgrenze ausblenden");
        assertNotNull(hide);

        hide.action().run();
        assertFalse(borders.enabledFor(player));
        assertNotNull(action("Dorfgrenze anzeigen"));
        assertNotNull(action("Dorf vermessen"));
    }

    @Test
    void buildingInfoListsWorkersAndOpensExistingResidentMenu() throws Exception {
        java.util.UUID residentId = java.util.UUID.randomUUID();
        var resident = new eu.praxios.blocklords.model.Resident(village.id(), residentId,
                eu.praxios.blocklords.model.Resident.Status.CONFIRMED, true,
                new eu.praxios.blocklords.model.BlockLink(player.getWorld().getUID(), 1, 64, 1),
                null, 1, 1, "Ingrid", 7, false);
        residentRepository.touchAll(village.id(), java.util.List.of(resident));
        residents.loadInitial(villages.all());
        long buildingId = insertBuilding(eu.praxios.blocklords.model.BlueprintType.FARM);
        construction.refresh(village.id());
        await(() -> !construction.buildings(village.id()).isEmpty());
        var building = construction.buildings(village.id()).getFirst();
        workerRepository.assign(village.id(), residentId, buildingId, eu.praxios.blocklords.model.Worker.Job.FARMER);
        workers.refresh(village.id());
        await(() -> workers.workers(village.id()).size() == 1);

        ui.openBuildingInfo(player, village, building);
        UiAction worker = action("Arbeiter #1");
        assertNotNull(worker);
        assertTrue(worker.lore().stream().anyMatch(line -> line.contains("Ingrid #7")));
        worker.action().run();
        assertNotNull(action("Arbeitszuweisung aufheben"));
        action("Zurück").action().run();
        assertNotNull(action("Arbeiter #1"));
    }

    @Test
    void builderHutChestPersistsAutoSwitch() throws Exception {
        long buildingId = insertBuilding(eu.praxios.blocklords.model.BlueprintType.BAUHUETTE);
        construction.refresh(village.id());
        await(() -> !construction.buildings(village.id()).isEmpty());
        var building = construction.buildings(village.id()).getFirst();

        ui.openBuildingInfo(player, village, building);
        UiAction toggle = action("Build auto: OFF");
        assertNotNull(toggle);
        toggle.action().run();
        await(() -> builderService.autoEnabled(buildingId));
        assertNotNull(action("Build auto: ON"));

        action("Build auto: ON").action().run();
        await(() -> !builderService.autoEnabled(buildingId));
        assertNotNull(action("Build auto: OFF"));
    }

    private long insertBuilding(eu.praxios.blocklords.model.BlueprintType type) throws Exception {
        return database.inTransaction(connection -> {
            try (var statement = connection.prepareStatement(
                    "INSERT INTO buildings(village_id, type, level, world_uuid, x, y, z, rotation, created_at) "
                            + "VALUES (?, ?, 1, ?, 20, 65, 20, 0, 1)", java.sql.Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, village.id());
                statement.setString(2, type.name());
                statement.setString(3, player.getWorld().getUID().toString());
                statement.executeUpdate();
                try (var keys = statement.getGeneratedKeys()) {
                    keys.next();
                    return keys.getLong(1);
                }
            }
        });
    }

    private UiAction action(String name) {
        var top = player.getOpenInventory().getTopInventory();
        if (top == null || !(top.getHolder() instanceof ActionMenuHolder holder)) return null;
        return holder.actions().stream().filter(action -> action.name().startsWith(name)).findFirst().orElse(null);
    }

    private void await(CheckedCondition condition) throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            server.getScheduler().performTicks(1);
            if (condition.getAsBoolean()) return;
            Thread.sleep(25);
        }
        fail("Dorfvermessung wurde nicht abgeschlossen");
    }

    private interface CheckedCondition {
        boolean getAsBoolean() throws Exception;
    }
}
