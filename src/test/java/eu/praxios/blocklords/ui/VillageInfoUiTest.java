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
        ConstructionService construction = new ConstructionService(new ConstructionRepository(database), villageRepository,
                villages, storage, storageRepository, null, tasks, audit);
        construction.loadInitial(villages.all());
        ResidentService residents = new ResidentService(plugin, () -> settings, new ResidentRepository(database),
                villages, tasks, audit, scanner);
        residents.loadInitial(villages.all());
        WorkerService workers = new WorkerService(new WorkerRepository(database), storageRepository, construction,
                villages, residents, tasks, audit, () -> settings);
        workers.loadInitial(villages.all());
        borders = new ChunkBorderService(plugin, villages, () -> settings);
        ui = new UiService(() -> settings, villages, null, scanner, tasks, construction, storage, workers, null,
                residents, null, null, null, null, null, null, null, borders);
    }

    @AfterEach
    void close() throws Exception {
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
