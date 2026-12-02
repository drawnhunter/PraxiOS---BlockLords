package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.*;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ResearchServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private PluginMock plugin;
    private TaskRunner tasks;
    private Database database;
    private VillageRepository villageRepository;
    private StorageRepository storageRepository;
    private ResearchRepository researchRepository;
    private ConstructionService construction;
    private ResearchService research;
    private Village village;
    private PlayerMock player;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("research-service.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        BlockLordsConfig settings = new BlockLordsConfig(yaml);
        AuditService audit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("test"), () -> settings));
        player = server.addPlayer();
        villageRepository = new VillageRepository(database);
        village = villageRepository.createVillage("Forschung", player.getUniqueId(),
                new ClaimRegion(java.util.UUID.randomUUID(), 0, 64, 0, 48), 4, 20, false, 21);
        while (village.level() < 4) village = villageRepository.addXp(village.id(), 100);
        VillageService villages = new VillageService(villageRepository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        storageRepository = new StorageRepository(database);
        researchRepository = new ResearchRepository(database);
        ConstructionRepository constructionRepository = new ConstructionRepository(database);
        StorageService storageService = new StorageService(() -> settings, storageRepository, constructionRepository,
                tasks, audit, villages);
        storageService.loadInitial(villages.all());
        construction = new ConstructionService(constructionRepository, villageRepository, villages, storageService,
                storageRepository, null, tasks, audit);
        construction.loadInitial(List.of(village));
        research = new ResearchService(plugin, () -> settings, researchRepository, villageRepository,
                storageRepository, villages, construction, tasks, audit);
        research.loadInitial(List.of(village));
    }

    @AfterEach
    void close() throws Exception {
        if (tasks != null) tasks.close();
        if (database != null) database.close();
        if (server != null) MockBukkit.unmock();
    }

    @Test
    void farmResearchRequiresStageIAndChargesApprovedCost() throws Exception {
        addBuilding(BlueprintType.BIBLIOTHEK);
        construction.loadInitial(List.of(village));
        research.startResearch(player, village, ResearchService.FARM_II);
        assertTrue(researchRepository.find(village.id()).isEmpty());

        addBuilding(BlueprintType.FARM);
        construction.loadInitial(List.of(village));
        storageRepository.deposit(village.id(), player.getUniqueId(), ResourceType.HOLZ, 64, 1_728);
        storageRepository.deposit(village.id(), player.getUniqueId(), ResourceType.STEIN, 32, 1_728);
        storageRepository.deposit(village.id(), player.getUniqueId(), ResourceType.SMARAGD, 16, 1_728);
        research.startResearch(player, village, ResearchService.FARM_II);
        settleDatabase();
        assertEquals(1, researchRepository.find(village.id()).size());
        assertEquals(ResearchService.FARM_II, researchRepository.find(village.id()).getFirst().key());
        assertEquals(32, storageRepository.balances(village.id()).get(ResourceType.HOLZ));
        assertEquals(16, storageRepository.balances(village.id()).get(ResourceType.STEIN));
        assertEquals(8, storageRepository.balances(village.id()).get(ResourceType.SMARAGD));
    }

    @Test
    void completedProjectSetsOnlyItsOwnBlueprintFeature() throws Exception {
        researchRepository.start(village.id(), ResearchService.FARM_II, -1_000L);
        var method = ResearchService.class.getDeclaredMethod("checkDue");
        method.setAccessible(true);
        method.invoke(research);
        await(() -> villageRepository.features(village.id()).getOrDefault("RESEARCH_FARM_II", false));
        settleDatabase();
        assertTrue(villageRepository.features(village.id()).getOrDefault("RESEARCH_FARM_II", false));
        assertFalse(villageRepository.features(village.id()).getOrDefault("RESEARCH_MINE_II", false));
        assertTrue(construction.available(village).contains(BlueprintType.FARM_II));
        assertFalse(construction.available(village).contains(BlueprintType.MINE_II));
        assertFalse(construction.available(village).contains(BlueprintType.WOHNHAUS_II));
    }

    private void addBuilding(BlueprintType type) throws Exception {
        database.inTransaction(connection -> {
            try (var statement = connection.prepareStatement(
                    "INSERT INTO buildings(village_id, type, level, world_uuid, x, y, z, rotation, created_at) "
                            + "VALUES (?, ?, 1, ?, 0, 64, 0, 0, 1)")) {
                statement.setLong(1, village.id());
                statement.setString(2, type.name());
                statement.setString(3, village.region().world().toString());
                statement.executeUpdate();
            }
            return null;
        });
    }

    private void settleDatabase() throws Exception {
        for (int pass = 0; pass < 3; pass++) {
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
        fail("Asynchrone Forschungsaktion wurde nicht abgeschlossen");
    }

    private interface CheckedCondition {
        boolean getAsBoolean() throws Exception;
    }
}
