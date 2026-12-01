package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ActiveConstructionServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private PluginMock plugin;
    private TaskRunner tasks;
    private Database database;
    private VillageRepository villageRepository;
    private ConstructionRepository constructionRepository;
    private ConstructionQueueRepository queues;
    private VillageService villages;
    private ConstructionService construction;
    private ActiveConstructionService active;
    private ConstructionGuideService guides;
    private ConstructionMaterialService materials;
    private BatchExecutorStub batches;
    private Village village;
    private PlayerMock player;
    private WorldMock world;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("active-construction.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        BlockLordsConfig settings = new BlockLordsConfig(yaml);
        LogService logs = new LogService(Logger.getLogger("test"), () -> settings);
        AuditService audit = new AuditService(new AuditRepository(database), tasks, logs);
        villageRepository = new VillageRepository(database);
        constructionRepository = new ConstructionRepository(database, new MissionRepository(database, villageRepository));
        queues = new ConstructionQueueRepository(database, new MissionRepository(database, villageRepository));
        world = server.addSimpleWorld("world");
        world.loadChunk(0, 0);
        player = server.addPlayer();
        player.teleport(new Location(world, 0, 65, 0));
        village = villageRepository.createVillage("Bautest", player.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 48), 4, 20, false, 21);
        villages = new VillageService(villageRepository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        StorageRepository storageRepository = new StorageRepository(database);
        StorageService storage = new StorageService(() -> settings, storageRepository, constructionRepository, tasks, audit, villages);
        storage.loadInitial(villages.all());
        FaweBuilder fawe = new FaweBuilder(plugin, tasks, logs, () -> settings);
        construction = new ConstructionService(constructionRepository, villageRepository, villages, storage,
                storageRepository, fawe, tasks, audit);
        construction.loadInitial(villages.all());
        guides = new ConstructionGuideService(plugin, () -> settings);
        materials = new ConstructionMaterialService(audit);
        batches = new BatchExecutorStub();
        active = new ActiveConstructionService(plugin, construction, constructionRepository, queues, villageRepository,
                villages, new ProtectionService(villages, audit, () -> settings), new OwnershipRepository(database),
                BlueprintCatalog.legacy(), batches, tasks, audit, guides, materials, () -> settings);
        construction.setActiveConstruction(active);
        active.loadInitial();
    }

    @AfterEach
    void close() throws Exception {
        if (active != null) active.close();
        if (tasks != null) tasks.close();
        if (database != null) database.close();
        if (server != null) MockBukkit.unmock();
    }

    @Test
    void automaticBuildUsesExactCostsAndCompletesOnce() throws Exception {
        BuildSite site = createReadySite();

        active.start(player, village);
        await(() -> construction.buildings(village.id()).size() == 1);

        assertEquals(0, count(site, ResourceType.HOLZ));
        assertEquals(0, count(site, ResourceType.STEIN));
        assertEquals(0, guides.count(site.id()));
        assertTrue(queues.findBlocks(site.id()).isEmpty());
        assertTrue(queues.baseline(site.id()).isEmpty());
        assertEquals(1, construction.buildings(village.id()).size());
        assertEquals(Material.CHEST, world.getBlockAt(8, 66, 3).getType());
        assertEquals(BlueprintBlocks.blocks(BlueprintType.RATHAUS).stream()
                .filter(offset -> offset.x() == 2 && offset.y() == 1 && offset.z() == 0)
                .findFirst().orElseThrow().data(), world.getBlockAt(8, 66, 0).getBlockData());
        assertEquals(BlueprintBlocks.blocks(BlueprintType.RATHAUS).stream()
                .filter(offset -> offset.x() == 2 && offset.y() == 2 && offset.z() == 0)
                .findFirst().orElseThrow().data(), world.getBlockAt(8, 67, 0).getBlockData());
        assertTrue(villageRepository.findById(village.id()).orElseThrow().xp() > 20);
    }

    @Test
    void manualPlacementDoesNotChargeChestAndRejectsWrongBlock() throws Exception {
        BuildSite site = createPausedSite();
        Block target = world.getBlockAt(6, 65, 0);
        BlockPlaceEvent correct = place(player, target, Material.COBBLESTONE);

        assertTrue(active.handlePlace(correct));
        assertFalse(correct.isCancelled());
        assertEquals(1, active.progress(site.id()).built());
        assertEquals(0, active.progress(site.id()).autoBuilt());
        assertEquals(32, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));

        PlayerMock second = server.addPlayer();
        addCitizen(second);
        BlockPlaceEvent duplicate = place(second, target, Material.COBBLESTONE);
        assertTrue(active.handlePlace(duplicate));
        assertEquals(1, active.progress(site.id()).built());
        await(() -> countRowsUnchecked("mission_events") == 1);

        BlockPlaceEvent wrong = place(second, world.getBlockAt(7, 65, 0), Material.STONE_BRICKS);
        assertTrue(active.handlePlace(wrong));
        assertTrue(wrong.isCancelled());
        assertEquals(1, active.progress(site.id()).built());
        assertEquals(24, guides.count(site.id()));
    }

    @Test
    void hammerWorksWhilePausedAndReconcilesAfterBreak() throws Exception {
        BuildSite site = createPausedSite();
        active.giveHammer(player, village);
        ItemStack hammer = Arrays.stream(player.getInventory().getContents()).filter(Objects::nonNull)
                .filter(active::isHammer).findFirst().orElseThrow();

        active.useHammer(player, hammer);
        assertEquals(1, active.progress(site.id()).built());
        active.useHammer(player, hammer);
        assertEquals(1, active.progress(site.id()).built());
        for (int index = 0; index < 3; index++) {
            world.setGameTime(world.getGameTime() + 10);
            active.useHammer(player, hammer);
        }
        assertEquals(4, active.progress(site.id()).built());
        assertEquals(4, active.progress(site.id()).autoBuilt());
        assertEquals(31, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));

        materials.reconcile(player, site, construction.chestFor(site), queues.baseline(site.id()), 4, 99);
        assertEquals(31, count(site, ResourceType.HOLZ));

        Block broken = world.getBlockAt(6, 65, 0);
        broken.setType(Material.AIR);
        active.handleBreak(new BlockBreakEvent(broken, player));
        await(() -> active.progress(site.id()).autoBuilt() == 3);
        assertEquals(32, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));
    }

    @Test
    void reloadRestoresProgressWithoutDuplicatingGuides() throws Exception {
        BuildSite site = createPausedSite();
        active.giveHammer(player, village);
        ItemStack hammer = Arrays.stream(player.getInventory().getContents()).filter(Objects::nonNull)
                .filter(active::isHammer).findFirst().orElseThrow();
        active.useHammer(player, hammer);
        await(() -> builtRows(site.id()) == 1);
        assertEquals(24, guides.count(site.id()));

        active.loadInitial();

        assertEquals(1, active.progress(site.id()).built());
        assertEquals(1, active.progress(site.id()).autoBuilt());
        assertEquals(24, guides.count(site.id()));
        assertTrue(active.isPaused(site.id()));
        assertEquals(32, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));
    }

    @Test
    void cancelReturnsOnlyRemainingMaterialsAndKeepsBuiltBlocks() throws Exception {
        BuildSite site = createPausedSite();
        active.giveHammer(player, village);
        ItemStack hammer = Arrays.stream(player.getInventory().getContents()).filter(Objects::nonNull)
                .filter(active::isHammer).findFirst().orElseThrow();
        active.useHammer(player, hammer);

        active.requestCancel(player, village, site);
        await(() -> construction.sites(village.id()).isEmpty());

        assertEquals(32, countInventory(player, ResourceType.HOLZ));
        assertEquals(16, countInventory(player, ResourceType.STEIN));
        assertEquals(Material.COBBLESTONE, world.getBlockAt(6, 65, 0).getType());
        assertEquals(Material.AIR, world.getBlockAt(8, 66, 3).getType());
        assertTrue(queues.findBlocks(site.id()).isEmpty());
        assertEquals(0, guides.count(site.id()));
        assertTrue(construction.buildings(village.id()).isEmpty());
    }

    @Test
    void physicalChestIsLockedDuringConstruction() throws Exception {
        BuildSite site = createPausedSite();
        var listener = new eu.praxios.blocklords.listener.BuilderChestProtectionListener(construction);
        var view = player.openInventory(construction.chestFor(site).getInventory());
        var event = new org.bukkit.event.inventory.InventoryOpenEvent(view);

        listener.onOpen(event);

        assertTrue(event.isCancelled());
        player.closeInventory();
        construction.fund(player, village);
        assertEquals(32, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));
    }

    private BuildSite createReadySite() throws Exception {
        BuildLocation origin = new BuildLocation(world.getUID(), 6, 65, 0, 0);
        assertTrue(construction.previewAt(player, village, BlueprintType.RATHAUS, origin));
        assertTrue(construction.confirmPreview(player));
        await(() -> !construction.sites(village.id()).isEmpty());
        BuildSite site = construction.sites(village.id()).getFirst();
        Chest chest = (Chest) world.getBlockAt(8, 66, 3).getState();
        site.required().forEach((resource, amount) -> chest.getInventory().addItem(new ItemStack(resource.canonicalItem(), amount)));
        constructionRepository.reconcileFromChest(site.id(), site.required());
        construction.refresh(village.id());
        await(() -> construction.selectedSite(player, village).orElseThrow().complete());
        return construction.selectedSite(player, village).orElseThrow();
    }

    private BuildSite createPausedSite() throws Exception {
        BuildSite site = createReadySite();
        batches.fail = true;
        active.start(player, village);
        await(() -> active.hasQueue(site.id()) && active.isPaused(site.id()) && !active.isInFlight(site.id()));
        return site;
    }

    private BlockPlaceEvent place(PlayerMock actor, Block block, Material material) {
        var previous = block.getState();
        block.setType(material);
        return new BlockPlaceEvent(block, previous, block.getRelative(0, -1, 0),
                new ItemStack(material), actor, true, EquipmentSlot.HAND);
    }

    private void addCitizen(PlayerMock citizen) throws Exception {
        database.inTransaction(connection -> {
            try (var statement = connection.prepareStatement(
                    "INSERT INTO members(village_id, player_uuid, role, joined_at) VALUES (?, ?, 'BUERGER', 1)")) {
                statement.setLong(1, village.id());
                statement.setString(2, citizen.getUniqueId().toString());
                statement.executeUpdate();
            }
            return null;
        });
        villages.loadInitial();
    }

    private int builtRows(long siteId) {
        try {
            return (int) queues.findBlocks(siteId).stream()
                    .filter(block -> block.state() == ConstructionBlock.State.BUILT).count();
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private int countInventory(PlayerMock actor, ResourceType resource) {
        return Arrays.stream(actor.getInventory().getContents()).filter(Objects::nonNull)
                .filter(item -> resource.accepts(item.getType())).mapToInt(ItemStack::getAmount).sum();
    }

    private int count(BuildSite site, ResourceType resource) {
        Chest chest = construction.chestFor(site);
        return Arrays.stream(chest.getInventory().getContents()).filter(Objects::nonNull)
                .filter(item -> resource.accepts(item.getType())).mapToInt(ItemStack::getAmount).sum();
    }

    private int countRows(String table) throws Exception {
        return database.read(connection -> {
            try (var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
                result.next();
                return result.getInt(1);
            }
        });
    }

    private int countRowsUnchecked(String table) {
        try {
            return countRows(table);
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private void await(BooleanSupplier condition) throws Exception {
        for (int attempt = 0; attempt < 240; attempt++) {
            server.getScheduler().performTicks(1);
            if (condition.getAsBoolean()) return;
            Thread.sleep(25);
        }
        fail("Asynchrone Bauaktion wurde nicht abgeschlossen");
    }

    private final class BatchExecutorStub implements ConstructionBatchExecutor {
        private boolean fail;

        @Override
        public void pasteBatch(List<WorldBlock> blocks, java.util.function.Consumer<Integer> success,
                               java.util.function.Consumer<Throwable> failure) {
            if (fail) {
                failure.accept(new IllegalStateException("pause"));
                return;
            }
            for (WorldBlock block : blocks) {
                world.getBlockAt(block.location().x(), block.location().y(), block.location().z())
                        .setBlockData(block.data());
            }
            success.accept(blocks.size());
        }
    }
}
