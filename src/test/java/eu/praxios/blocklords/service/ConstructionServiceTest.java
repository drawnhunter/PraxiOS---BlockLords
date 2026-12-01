package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.*;
import io.papermc.paper.math.Position;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ConstructionServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private TaskRunner tasks;
    private Database database;
    private ConstructionRepository repository;
    private StorageRepository storageRepository;
    private ConstructionService construction;
    private Village village;
    private PreviewPlayer player;
    private WorldMock world;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("construction-service.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        BlockLordsConfig settings = new BlockLordsConfig(yaml);
        LogService logs = new LogService(Logger.getLogger("test"), () -> settings);
        AuditService audit = new AuditService(new AuditRepository(database), tasks, logs);

        VillageRepository villageRepository = new VillageRepository(database);
        ConstructionRepository constructionRepository = new ConstructionRepository(database);
        storageRepository = new StorageRepository(database);
        repository = constructionRepository;

        world = server.addSimpleWorld("world");
        player = new PreviewPlayer(server);
        server.addPlayer(player);
        player.teleport(new Location(world, 0, 65, 0));
        village = villageRepository.createVillage("Testdorf", player.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 48), 4, 20, false, 21);
        VillageService villages = new VillageService(villageRepository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        StorageService storage = new StorageService(() -> settings, storageRepository, constructionRepository, tasks, audit, villages);
        storage.loadInitial(villages.all());
        FaweBuilder builder = new FaweBuilder(plugin, tasks, logs, () -> settings);
        construction = new ConstructionService(constructionRepository, villageRepository, villages, storage,
                storageRepository, builder, tasks, audit);
        construction.loadInitial(villages.all());
    }

    @AfterEach
    void close() throws Exception {
        if (tasks != null) tasks.close();
        if (database != null) database.close();
        if (server != null) MockBukkit.unmock();
    }

    @Test
    void confirmCreatesChestInsideAndPersistsIt() throws Exception {
        BuildLocation origin = new BuildLocation(world.getUID(), 6, 65, 0, 0);
        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS, origin));
        assertTrue(construction.confirmPreview(player));
        await(() -> world.getBlockAt(8, 66, 3).getType() == Material.CHEST);

        List<BuildSite> sites = repository.findSites(village.id());
        assertEquals(1, sites.size());
        assertEquals(new BlockLink(world.getUID(), 8, 66, 3), sites.getFirst().chest());
        await(() -> construction.siteAtChest(world.getBlockAt(8, 66, 3)).isPresent());
        assertNotEquals(Material.CHEST, world.getBlockAt(player.getLocation()).getType());
    }

    @Test
    void confirmRotatesInsideChestWithPreview() throws Exception {
        BuildLocation origin = new BuildLocation(world.getUID(), 10, 65, 10, 90);
        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS, origin));
        assertTrue(construction.confirmPreview(player));
        await(() -> world.getBlockAt(7, 66, 12).getType() == Material.CHEST);
        assertEquals(new BlockLink(world.getUID(), 7, 66, 12), repository.findSites(village.id()).getFirst().chest());
    }

    @Test
    void centeredRotationKeepsPivotAndPersistsAdjustedSite() throws Exception {
        BuildLocation origin = new BuildLocation(world.getUID(), 6, 65, 0, 0);
        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS, origin));
        assertTrue(construction.rotatePreview(player, 90));
        assertTrue(construction.confirmPreview(player));
        await(() -> world.getBlockAt(7, 66, 2).getType() == Material.CHEST);

        BuildSite site = repository.findSites(village.id()).getFirst();
        assertEquals(new BuildLocation(world.getUID(), 10, 65, 0, 90), site.location());
        assertEquals(new BlockLink(world.getUID(), 7, 66, 2), site.chest());
    }

    @Test
    void confirmRejectsBlockedInsideChestPositionBeforeCreatingSite() throws Exception {
        BuildLocation origin = new BuildLocation(world.getUID(), 6, 65, 0, 0);
        world.getBlockAt(8, 66, 3).setType(Material.STONE);
        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS, origin));
        assertFalse(construction.confirmPreview(player));
        assertTrue(repository.findSites(village.id()).isEmpty());
        assertEquals(Material.STONE, world.getBlockAt(8, 66, 3).getType());
    }

    @Test
    void contributeMovesInventoryIntoChestAndMarksSiteReady() throws Exception {
        BuildSite site = createSite(new BuildLocation(world.getUID(), 6, 65, 0, 0));
        player.getInventory().addItem(new ItemStack(Material.OAK_LOG, 32), new ItemStack(Material.COBBLESTONE, 16));
        construction.contribute(player, village);
        await(() -> construction.sites(village.id()).getFirst().status() == BuildSite.Status.READY);

        Chest chest = (Chest) world.getBlockAt(8, 66, 3).getState();
        assertEquals(32, count(chest, Material.OAK_LOG));
        assertEquals(16, count(chest, Material.COBBLESTONE));
        assertFalse(player.getInventory().contains(Material.OAK_LOG));
        assertFalse(player.getInventory().contains(Material.COBBLESTONE));
    }

    @Test
    void fundMovesStorageIntoChestAndMarksSiteReady() throws Exception {
        BuildSite site = createSite(new BuildLocation(world.getUID(), 6, 65, 0, 0));
        storageRepository.deposit(village.id(), player.getUniqueId(), ResourceType.HOLZ, 32, 100);
        storageRepository.deposit(village.id(), player.getUniqueId(), ResourceType.STEIN, 16, 100);
        construction.fund(player, village);
        await(() -> construction.sites(village.id()).getFirst().status() == BuildSite.Status.READY);

        Chest chest = (Chest) world.getBlockAt(8, 66, 3).getState();
        assertEquals(32, count(chest, Material.OAK_LOG));
        assertEquals(16, count(chest, Material.COBBLESTONE));
        assertEquals(0, storageRepository.balances(village.id()).getOrDefault(ResourceType.HOLZ, 0));
        assertEquals(0, storageRepository.balances(village.id()).getOrDefault(ResourceType.STEIN, 0));
    }

    @Test
    void jobSiteUsesBlueprintCoordinatesAndRotation() {
        Building building = new Building(1, village.id(), BlueprintType.FARM, 1,
                new BuildLocation(world.getUID(), 10, 65, 10, 90), 1, null);
        Location jobSite = construction.jobSiteLocation(building);
        assertNotNull(jobSite);
        assertEquals(8, jobSite.getBlockX());
        assertEquals(66, jobSite.getBlockY());
        assertEquals(13, jobSite.getBlockZ());
    }

    @Test
    void cancelReturnsAllItemsAndChestCannotBeBroken() throws Exception {
        createSite(new BuildLocation(world.getUID(), 6, 65, 0, 0));
        player.getInventory().addItem(new ItemStack(Material.OAK_LOG, 32), new ItemStack(Material.COBBLESTONE, 16));
        construction.contribute(player, village);
        await(() -> construction.sites(village.id()).getFirst().status() == BuildSite.Status.READY);

        org.bukkit.block.Block chestBlock = world.getBlockAt(8, 66, 3);
        var listener = new eu.praxios.blocklords.listener.BuilderChestProtectionListener(construction);
        org.bukkit.event.block.BlockBreakEvent breakEvent = new org.bukkit.event.block.BlockBreakEvent(chestBlock, player);
        listener.onBreak(breakEvent);
        assertTrue(breakEvent.isCancelled());

        construction.cancelSite(player, village, construction.sites(village.id()).getFirst().id());
        await(() -> construction.sites(village.id()).isEmpty());
        assertTrue(player.getInventory().contains(Material.OAK_LOG, 32));
        assertTrue(player.getInventory().contains(Material.COBBLESTONE, 16));
        assertEquals(Material.AIR, chestBlock.getType());
    }

    @Test
    void movementReassertsBatchedPreviewOnlyAfterTenTicks() {
        BuildLocation origin = new BuildLocation(world.getUID(), 6, 65, 0, 0);
        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS, origin));
        assertEquals(1, player.batches.size());

        Location entrance = new Location(world, 8, 66, 0);
        BlockData expected = BlueprintBlocks.blocks(BlueprintType.RATHAUS).stream()
                .filter(offset -> offset.x() == 2 && offset.y() == 1 && offset.z() == 0)
                .findFirst().orElseThrow().data();
        assertEquals(expected, player.batches.getFirst().get(entrance));
        assertEquals(Material.AIR, world.getBlockAt(entrance).getType());

        player.sendBlockChange(entrance, Material.AIR.createBlockData());
        var listener = new eu.praxios.blocklords.listener.PlacementModeListener(null, construction);
        var movement = new org.bukkit.event.player.PlayerMoveEvent(player, player.getLocation(),
                player.getLocation().clone().add(0.1, 0, 0));
        listener.onMove(movement);
        assertEquals(1, player.batches.size());

        world.setGameTime(world.getGameTime() + 10);
        listener.onMove(movement);
        assertEquals(2, player.batches.size());
        assertEquals(expected, player.batches.get(1).get(entrance));
        assertEquals(Material.AIR, world.getBlockAt(entrance).getType());

        listener.onMove(movement);
        assertEquals(2, player.batches.size());
    }

    @Test
    void existingSiteReservesItsWholePlanAgainstOverlappingPreview() throws Exception {
        BuildSite first = createSite(new BuildLocation(world.getUID(), 6, 65, 0, 0));

        assertFalse(construction.previewAt(player, village, BlueprintType.RATHAUS,
                new BuildLocation(world.getUID(), 6, 65, 0, 0)));
        assertFalse(construction.hasPreview(player));
        assertEquals(1, repository.findSites(village.id()).size());

        assertFalse(construction.previewAt(player, village, BlueprintType.RATHAUS,
                new BuildLocation(world.getUID(), 7, 65, 0, 0)));
        assertFalse(construction.hasPreview(player));
        assertEquals(1, repository.findSites(village.id()).size());

        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS,
                new BuildLocation(world.getUID(), 20, 65, 0, 0)));
        assertTrue(construction.confirmPreview(player));
        await(() -> construction.sites(village.id()).size() == 2);
        assertTrue(repository.findSites(village.id()).stream().anyMatch(site -> site.id() == first.id()));
    }

    private BuildSite createSite(BuildLocation origin) throws Exception {
        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS, origin));
        assertTrue(construction.confirmPreview(player));
        await(() -> construction.sites(village.id()).size() == 1);
        return repository.findSites(village.id()).getFirst();
    }

    private int count(Chest chest, Material material) {
        int count = 0;
        for (ItemStack item : chest.getInventory().getContents()) {
            if (item != null && item.getType() == material) count += item.getAmount();
        }
        return count;
    }

    private void await(BooleanSupplier condition) throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            server.getScheduler().performTicks(1);
            if (condition.getAsBoolean()) return;
            Thread.sleep(25);
        }
        fail("Asynchrone Baustellenaktion wurde nicht abgeschlossen");
    }

    private static final class PreviewPlayer extends PlayerMock {
        private final List<Map<Position, BlockData>> batches = new ArrayList<>();

        private PreviewPlayer(ServerMock server) {
            super(server, "PreviewPlayer");
        }

        @Override
        public void sendMultiBlockChange(Map<? extends Position, BlockData> changes) {
            Map<Position, BlockData> copy = new LinkedHashMap<>();
            copy.putAll(changes);
            batches.add(copy);
            super.sendMultiBlockChange(changes);
        }
    }
}
