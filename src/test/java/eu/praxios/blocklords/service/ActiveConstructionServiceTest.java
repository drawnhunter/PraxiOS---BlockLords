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
    private eu.praxios.blocklords.ui.UiService ui;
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
        ui = new eu.praxios.blocklords.ui.UiService(() -> settings, villages, null, null, tasks, construction,
                storage, null, null, null, null, null);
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
    void guidedStartShowsFoundationWithoutAutomaticWork() throws Exception {
        BuildSite site = createReadySite();

        active.start(player, village);
        await(() -> active.hasQueue(site.id()) && active.isPaused(site.id()));

        assertEquals(0, batches.calls);
        assertFalse(active.isInFlight(site.id()));
        assertEquals(0, active.progress(site.id()).built());
        assertEquals(0, active.progress(site.id()).autoBuilt());
        assertEquals(25, guides.count(site.id()));
        assertEquals(32, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));
        assertEquals(0, builtRows(site.id()));
    }

    @Test
    void automaticBuildUsesExactCostsAndCompletesOnce() throws Exception {
        BuildSite site = createReadySite();

        active.startAutomatic(player, village);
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
    void builderPlacesSingleBlocksWithSharedCostsAndSafePause() throws Exception {
        BuildSite site = createPausedSite();
        UUID builder = UUID.randomUUID();
        assertTrue(active.startBuilder(player, village, site.id()));
        assertTrue(active.isBuilderActive(site.id()));
        assertFalse(active.isPaused(site.id()));

        for (int index = 0; index < 4; index++) {
            assertEquals(ActiveConstructionService.BuilderStep.BUILT, active.builderStep(site.id(), builder));
        }
        assertEquals(4, active.progress(site.id()).built());
        assertEquals(4, active.progress(site.id()).autoBuilt());
        assertEquals(31, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));
        assertEquals(0, batches.calls);
        await(() -> builtRows(site.id()) == 4);
        assertTrue(queues.findBlocks(site.id()).stream().filter(block -> block.state() == ConstructionBlock.State.BUILT)
                .allMatch(block -> block.source() == ConstructionBlock.Source.BUILDER && builder.equals(block.actor())));

        active.pause(player, village);
        assertEquals(ActiveConstructionService.BuilderStep.PAUSED, active.builderStep(site.id(), builder));
        assertEquals(4, active.progress(site.id()).built());
        active.start(player, village);
        assertEquals(0, batches.calls);
    }

    @Test
    void builderCompletesExactlyOnceWhenInitiatorIsOffline() throws Exception {
        BuildSite site = createPausedSite();
        UUID builder = UUID.randomUUID();
        assertTrue(active.startBuilder(player, village, site.id()));
        int total = active.progress(site.id()).total();
        while (active.progress(site.id()).built() < total - 1) {
            assertEquals(ActiveConstructionService.BuilderStep.BUILT, active.builderStep(site.id(), builder));
        }
        assertEquals(ActiveConstructionService.BuilderStep.COMPLETE, active.builderStep(site.id(), builder));

        active.completeBuilder(null, player.getUniqueId(), builder, village, site.id());
        await(() -> construction.buildings(village.id()).size() == 1);

        assertEquals(1, construction.buildings(village.id()).size());
        assertEquals(0, count(site, ResourceType.HOLZ));
        assertEquals(0, count(site, ResourceType.STEIN));
        assertTrue(queues.findBlocks(site.id()).isEmpty());
        assertTrue(villageRepository.findById(village.id()).orElseThrow().xp() > 20);
        active.completeBuilder(null, player.getUniqueId(), builder, village, site.id());
        assertEquals(1, construction.buildings(village.id()).size());
    }

    @Test
    void automaticBuildPausesAtBatchBoundaryAndResumesOnlyExplicitly() throws Exception {
        var catalog = BlueprintCatalog.legacy();
        var builderChest = catalog.builderChest(BlueprintType.RATHAUS);
        int[] layers = new int[5];
        for (var block : catalog.blocks(BlueprintType.RATHAUS)) {
            if (block.x() == builderChest.x() && block.y() == builderChest.y() && block.z() == builderChest.z()) continue;
            layers[block.y()]++;
        }
        BuildSite site = createReadySite();
        active.start(player, village);
        await(() -> active.hasQueue(site.id()) && active.isPaused(site.id()));
        batches.defer = true;

        active.startAutomatic(player, village);
        assertEquals(1, batches.calls);
        active.pause(player, village);
        batches.completeNextBatch();
        assertEquals(layers[0], active.progress(site.id()).built());
        assertEquals(1, batches.calls);
        assertEquals(layers[1], guides.count(site.id()));

        active.start(player, village);
        assertTrue(active.isPaused(site.id()));
        assertEquals(1, batches.calls);
        assertEquals(layers[1], guides.count(site.id()));

        active.startAutomatic(player, village);
        assertEquals(2, batches.calls);
        batches.completeNextBatch();
        assertEquals(layers[0] + layers[1], active.progress(site.id()).built());
        assertEquals(3, batches.calls);

        active.start(player, village);
        batches.completeNextBatch();
        assertEquals(layers[0] + layers[1] + layers[2], active.progress(site.id()).built());
        assertTrue(active.isPaused(site.id()));
        assertEquals(3, batches.calls);
        assertEquals(layers[3], guides.count(site.id()));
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
        ItemStack hammer = active.hammerRecipe().create();

        active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));
        assertEquals(1, active.progress(site.id()).built());
        active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));
        assertEquals(1, active.progress(site.id()).built());
        for (int index = 0; index < 3; index++) {
            world.setGameTime(world.getGameTime() + 10);
            active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));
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
    void universalHammerUsesClickedSiteInsteadOfMenuSelection() throws Exception {
        BuildSite first = createPausedSite();
        BuildSite second = createPausedSite(BlueprintType.RATHAUS,
                new BuildLocation(world.getUID(), 20, 65, 0, 0));
        ItemStack hammer = active.hammerRecipe().create();
        construction.selectSite(player, first);

        active.useHammer(player, hammer, world.getBlockAt(20, 65, 0));
        assertEquals(0, active.progress(first.id()).built());
        assertEquals(1, active.progress(second.id()).built());
        assertEquals(second.id(), construction.selectedSiteId(player).orElseThrow());

        world.setGameTime(world.getGameTime() + 10);
        active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));

        assertEquals(1, active.progress(first.id()).built());
        assertEquals(1, active.progress(second.id()).built());
        assertEquals(first.id(), construction.selectedSiteId(player).orElseThrow());
        assertEquals(Material.COBBLESTONE, world.getBlockAt(6, 65, 0).getType());
        assertEquals(Material.COBBLESTONE, world.getBlockAt(20, 65, 0).getType());
        assertEquals(32, count(first, ResourceType.HOLZ));
        assertEquals(32, count(second, ResourceType.HOLZ));
    }

    @Test
    void universalHammerRejectsUnrelatedClickedBlockOutsideRange() throws Exception {
        BuildSite site = createPausedSite();
        ItemStack hammer = active.hammerRecipe().create();
        player.teleport(new Location(world, 50, 65, 0));

        active.useHammer(player, hammer, world.getBlockAt(50, 65, 0));

        assertEquals(0, active.progress(site.id()).built());
        assertEquals(Material.AIR, world.getBlockAt(6, 65, 0).getType());
    }

    @Test
    void universalHammerUsesUniqueNearbySiteAfterTargetMiss() throws Exception {
        BuildSite site = createPausedSite();
        ItemStack hammer = active.hammerRecipe().create();
        player.teleport(new Location(world, 0, 65, 0));

        active.useHammer(player, hammer);

        assertEquals(1, active.progress(site.id()).built());
        assertEquals(site.id(), construction.selectedSiteId(player).orElseThrow());
    }

    @Test
    void universalHammerRejectsEquallyNearSites() throws Exception {
        BuildSite first = createPausedSite();
        BuildSite second = createPausedSite(BlueprintType.RATHAUS,
                new BuildLocation(world.getUID(), 16, 65, 0, 0));
        ItemStack hammer = active.hammerRecipe().create();
        player.teleport(new Location(world, 13.5, 65, 0));

        active.useHammer(player, hammer);

        assertEquals(0, active.progress(first.id()).built());
        assertEquals(0, active.progress(second.id()).built());
    }

    @Test
    void universalHammerSneakWithoutBuilderNeverStartsFawe() throws Exception {
        BuildSite site = createPausedSite();
        ItemStack hammer = active.hammerRecipe().create();
        batches.defer = true;
        player.setSneaking(true);

        active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));
        active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));

        assertFalse(active.isInFlight(site.id()));
        assertTrue(active.isPaused(site.id()));
        assertEquals(0, active.progress(site.id()).built());
        assertEquals(0, batches.calls);
    }

    @Test
    void faweCommandRequiresPermissionAndNormalAutoDoesNotFallback() throws Exception {
        BuildSite site = createPausedSite();
        var command = new eu.praxios.blocklords.command.EconomyCommand(villages, construction,
                null, null, null, null, null, null, null);
        player.setOp(false);

        command.handle(player, new String[]{"build", "auto"});
        command.handle(player, new String[]{"build", "fawe"});

        assertEquals(0, batches.calls);
        assertTrue(active.isPaused(site.id()));

        player.addAttachment(plugin, "blocklords.fawe", true);
        batches.defer = true;
        command.handle(player, new String[]{"build", "fawe"});

        assertEquals(1, batches.calls);
        assertTrue(active.isInFlight(site.id()));
        assertFalse(active.isPaused(site.id()));
    }

    @Test
    void sneakControlsOnlyAssignedBuilderAndRespectsHutAuto() throws Exception {
        village = villageRepository.addXp(village.id(), VillageRepository.xpForNextLevel(village.level()));
        villages.updateVillage(village);
        createPausedSite(BlueprintType.BAUHUETTE, new BuildLocation(world.getUID(), 20, 65, 0, 0));
        active.startAutomatic(player, village);
        await(() -> construction.buildings(village.id()).size() == 1);
        Building hut = construction.buildings(village.id()).getFirst();
        BuildSite site = createPausedSite(BlueprintType.RATHAUS,
                new BuildLocation(world.getUID(), 50, 65, 0, 0));
        int batchCalls = batches.calls;

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        BlockLordsConfig testSettings = new BlockLordsConfig(yaml);
        AuditService testAudit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("builder-hammer-test"), () -> testSettings));
        UUID villagerId = world.spawn(new Location(world, 0, 65, 0), org.bukkit.entity.Villager.class).getUniqueId();
        ResidentRepository residentRepository = new ResidentRepository(database);
        residentRepository.touchAll(village.id(), List.of(new Resident(village.id(), villagerId,
                Resident.Status.CONFIRMED, true, new BlockLink(world.getUID(), 0, 64, 0),
                new BlockLink(world.getUID(), 0, 64, 0), 1, 1, "Testbuilder", 1, false)));
        ResidentService residents = new ResidentService(plugin, () -> testSettings, residentRepository,
                villages, tasks, testAudit);
        residents.loadInitial(villages.all());
        WorkerRepository workerRepository = new WorkerRepository(database);
        Worker worker = workerRepository.assign(village.id(), villagerId, hut.id(), Worker.Job.BUILDER);
        WorkerService workers = new WorkerService(workerRepository, new StorageRepository(database), construction,
                villages, residents, tasks, testAudit, () -> testSettings);
        workers.loadInitial(villages.all());
        BuilderWorkplaceRepository workplaceRepository = new BuilderWorkplaceRepository(database);
        workplaceRepository.setAuto(hut.id(), true, player.getUniqueId());
        BuilderAssignmentRepository assignmentRepository = new BuilderAssignmentRepository(database);
        assignmentRepository.assign(site.id(), worker.id(), player.getUniqueId());
        BuilderService builderService = new BuilderService(plugin, () -> testSettings, assignmentRepository,
                workplaceRepository, workers, residents, construction, active, villages, testAudit, tasks,
                villager -> false, new PathControlStub());
        builderService.loadInitial();
        construction.setBuilderService(builderService);
        ItemStack hammer = active.hammerRecipe().create();
        player.setSneaking(true);
        try {
            active.useHammer(player, hammer, world.getBlockAt(50, 65, 0));
            assertTrue(active.isBuilderActive(site.id()));
            assertFalse(active.isPaused(site.id()));
            assertEquals(batchCalls, batches.calls);

            active.useHammer(player, hammer, world.getBlockAt(50, 65, 0));
            assertFalse(active.isBuilderActive(site.id()));
            assertTrue(active.isPaused(site.id()));
            assertTrue(builderService.assignmentForSite(site.id()).isPresent());
            assertEquals(batchCalls, batches.calls);

            builderService.setAuto(player, village, hut.id(), false, () -> { });
            await(() -> !builderService.autoEnabled(hut.id()));
            active.useHammer(player, hammer, world.getBlockAt(50, 65, 0));

            assertFalse(active.isBuilderActive(site.id()));
            assertTrue(active.isPaused(site.id()));
            assertEquals(batchCalls, batches.calls);
        } finally {
            builderService.close();
        }
    }

    @Test
    void universalHammerAcceptsItsGuideEntity() throws Exception {
        BuildSite site = createPausedSite();
        ItemStack hammer = active.hammerRecipe().create();
        org.bukkit.entity.BlockDisplay guide = world.getEntitiesByClass(org.bukkit.entity.BlockDisplay.class)
                .stream().findFirst().orElseThrow();

        active.useHammer(player, hammer, guide);

        assertEquals(1, active.progress(site.id()).built());
        assertEquals(site.id(), construction.selectedSiteId(player).orElseThrow());
    }

    @Test
    void legacyHammerKeepsItsOriginalSiteBinding() throws Exception {
        BuildSite first = createPausedSite();
        BuildSite second = createPausedSite(BlueprintType.RATHAUS,
                new BuildLocation(world.getUID(), 20, 65, 0, 0));
        ItemStack legacy = new ItemStack(Material.BLAZE_ROD);
        var meta = legacy.getItemMeta();
        meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin, "construction_hammer"),
                org.bukkit.persistence.PersistentDataType.STRING, Long.toString(first.id()));
        legacy.setItemMeta(meta);

        active.useHammer(player, legacy);

        assertTrue(active.isHammer(legacy));
        assertFalse(active.hammerRecipe().isUniversal(legacy));
        assertEquals(1, active.progress(first.id()).built());
        assertEquals(0, active.progress(second.id()).built());
    }

    @Test
    void manualCrafterUsesBlueprintOrientationWithoutChargingChest() throws Exception {
        village = villageRepository.addXp(village.id(), VillageRepository.xpForNextLevel(village.level()));
        villages.updateVillage(village);
        BuildSite site = createPausedSite(BlueprintType.BAUHUETTE,
                new BuildLocation(world.getUID(), 20, 65, 0, 0));
        ConstructionBlock target = queues.findBlocks(site.id()).stream()
                .filter(block -> block.data().getMaterial() == Material.CRAFTER).findFirst().orElseThrow();
        Block block = world.getBlockAt(target.link().x(), target.link().y(), target.link().z());
        BlockData placed = org.bukkit.Bukkit.createBlockData(
                "minecraft:crafter[orientation=up_east,crafting=false,triggered=false]");

        BlockPlaceEvent event = place(player, block, placed);

        assertTrue(active.handlePlace(event));
        assertFalse(event.isCancelled());
        assertEquals(target.data(), block.getBlockData());
        assertEquals(1, active.progress(site.id()).built());
        assertEquals(0, active.progress(site.id()).autoBuilt());
        assertEquals(32, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));
        assertEquals(4, count(site, ResourceType.SMARAGD));
    }

    @Test
    void doorComparisonOnlyIgnoresUsageStates() {
        org.bukkit.block.data.type.Door target = (org.bukkit.block.data.type.Door) org.bukkit.Bukkit.createBlockData(
                "minecraft:oak_door[facing=south,half=lower,hinge=right,open=false,powered=false]");
        org.bukkit.block.data.type.Door used = (org.bukkit.block.data.type.Door) target.clone();
        used.setOpen(true);
        used.setPowered(true);
        assertTrue(ActiveConstructionService.matchesTarget(used, target));
        assertFalse(ActiveConstructionService.matchesTarget(org.bukkit.Bukkit.createBlockData(
                "minecraft:oak_door[facing=east,half=lower,hinge=right,open=true,powered=true]"), target));
        assertFalse(ActiveConstructionService.matchesTarget(org.bukkit.Bukkit.createBlockData(
                "minecraft:oak_door[facing=south,half=upper,hinge=right,open=true,powered=true]"), target));
        assertFalse(ActiveConstructionService.matchesTarget(org.bukkit.Bukkit.createBlockData(
                "minecraft:iron_door[facing=south,half=lower,hinge=right,open=true,powered=true]"), target));
    }

    @Test
    void manualDoorNormalizesAndCountsBothHalvesOnce() throws Exception {
        BuildSite site = createPausedSite();
        ConstructionBlock lower = queues.findBlocks(site.id()).stream()
                .filter(block -> block.data() instanceof org.bukkit.block.data.type.Door door
                        && door.getHalf() == org.bukkit.block.data.Bisected.Half.BOTTOM).findFirst().orElseThrow();
        ConstructionBlock upper = queues.findBlocks(site.id()).stream()
                .filter(block -> block.link().x() == lower.link().x() && block.link().z() == lower.link().z()
                        && block.link().y() == lower.link().y() + 1).findFirst().orElseThrow();
        Block lowerBlock = world.getBlockAt(lower.link().x(), lower.link().y(), lower.link().z());
        Block upperBlock = world.getBlockAt(upper.link().x(), upper.link().y(), upper.link().z());
        upperBlock.setBlockData(org.bukkit.Bukkit.createBlockData(
                "minecraft:oak_door[facing=south,half=upper,hinge=right,open=false,powered=false]"), false);
        BlockPlaceEvent event = place(player, lowerBlock, org.bukkit.Bukkit.createBlockData(
                "minecraft:oak_door[facing=south,half=lower,hinge=right,open=false,powered=false]"));

        assertTrue(active.handlePlace(event));
        assertFalse(event.isCancelled());
        assertEquals(lower.data(), lowerBlock.getBlockData());
        assertEquals(upper.data(), upperBlock.getBlockData());
        assertEquals(2, active.progress(site.id()).built());
        assertEquals(0, active.progress(site.id()).autoBuilt());
        assertEquals(32, count(site, ResourceType.HOLZ));
        assertEquals(16, count(site, ResourceType.STEIN));
        await(() -> builtRows(site.id()) == 2);
        assertTrue(queues.findBlocks(site.id()).stream()
                .filter(block -> block.ordinal() == lower.ordinal() || block.ordinal() == upper.ordinal())
                .allMatch(block -> block.state() == ConstructionBlock.State.BUILT
                        && block.source() == ConstructionBlock.Source.MANUAL
                        && player.getUniqueId().equals(block.actor())));

        for (Block doorBlock : List.of(lowerBlock, upperBlock)) {
            org.bukkit.block.data.type.Door used = (org.bukkit.block.data.type.Door) doorBlock.getBlockData();
            used.setOpen(true);
            used.setPowered(true);
            doorBlock.setBlockData(used, false);
        }
        assertTrue(active.startBuilder(player, village, site.id()));
        assertEquals(2, active.progress(site.id()).built());
        assertNotEquals(lower.link(), active.builderTarget(site.id()));
        assertNotEquals(upper.link(), active.builderTarget(site.id()));
        assertTrue(queues.findBlocks(site.id()).stream()
                .filter(block -> block.ordinal() == lower.ordinal() || block.ordinal() == upper.ordinal())
                .allMatch(block -> block.state() == ConstructionBlock.State.BUILT));
    }

    @Test
    void recipeMenuExplainsGridWithoutGivingFreeHammer() throws Exception {
        BuildSite site = createPausedSite();
        active.hammerRecipe().register();
        player.getInventory().clear();

        ui.openHammerRecipe(player, village, site);

        var holder = (eu.praxios.blocklords.ui.ActionMenuHolder) player.getOpenInventory().getTopInventory().getHolder();
        assertEquals(45, holder.actions().size());
        assertEquals(Material.OAK_PLANKS, holder.actions().get(10).icon());
        assertEquals(Material.COBBLESTONE, holder.actions().get(11).icon());
        assertEquals(Material.OAK_PLANKS, holder.actions().get(12).icon());
        assertEquals(Material.STICK, holder.actions().get(20).icon());
        assertEquals(Material.STICK, holder.actions().get(29).icon());
        assertEquals("Universeller Bauhammer", holder.actions().get(24).name());
        assertTrue(holder.actions().get(24).glint());
        assertTrue(Arrays.stream(player.getInventory().getContents()).noneMatch(active::isHammer));

        holder.actions().get(40).action().run();
        holder = (eu.praxios.blocklords.ui.ActionMenuHolder) player.getOpenInventory().getTopInventory().getHolder();
        assertTrue(holder.actions().stream().anyMatch(action -> action.name().equals("Bauhammer-Rezept")));
    }

    @Test
    void reloadRestoresProgressWithoutDuplicatingGuides() throws Exception {
        BuildSite site = createPausedSite();
        ItemStack hammer = active.hammerRecipe().create();
        active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));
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
        ItemStack hammer = active.hammerRecipe().create();
        active.useHammer(player, hammer, world.getBlockAt(6, 65, 0));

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
    void pausedMenuOffersGuideWithoutFaweAction() throws Exception {
        BuildSite site = createPausedSite();
        ui.openSite(player, village, site);
        var holder = (eu.praxios.blocklords.ui.ActionMenuHolder) player.getOpenInventory().getTopInventory().getHolder();
        var guide = holder.actions().stream().filter(action -> action.name().equals("Anleitung anzeigen"))
                .findFirst().orElseThrow();
        assertFalse(holder.actions().stream().anyMatch(action -> action.name().equals("Automatisch bauen")));
        assertFalse(holder.actions().stream().anyMatch(action -> action.name().equals("Bau fortsetzen")));

        guide.action().run();

        assertEquals(0, batches.calls);
        assertTrue(active.isPaused(site.id()));
        assertEquals(25, guides.count(site.id()));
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

    @Test
    void builderStandNeverOverlapsTargetBodyOrHead() {
        Location feet = new Location(world, 0.5, 65, 0.5);
        assertTrue(BuilderService.standIntersectsTarget(feet, new BlockLink(world.getUID(), 0, 65, 0)));
        assertTrue(BuilderService.standIntersectsTarget(feet, new BlockLink(world.getUID(), 0, 66, 0)));
        assertFalse(BuilderService.standIntersectsTarget(feet, new BlockLink(world.getUID(), 2, 65, 0)));
    }

    @Test
    void builderUsesSafeBaseStandForUnlimitedHeightButLimitedHorizontalReach() throws Exception {
        BuildSite site = createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 6, 65, 0, 0));
        Location stand = new Location(world, 0.5, 65, 0.5);
        BlockLink high = new BlockLink(world.getUID(), 2, 150, 0);
        assertTrue(BuilderService.withinWorkingArea(stand, high, site, 8));
        assertTrue(BuilderService.withinWorkingArea(stand, new BlockLink(world.getUID(), 3, 220, 1), site, 8));
        assertFalse(BuilderService.withinWorkingArea(stand, new BlockLink(world.getUID(), 20, 150, 0), site, 8));
        assertFalse(BuilderService.withinWorkingArea(stand.clone().subtract(0, 20, 0), high, site, 8));
        ConstructionBlock planned = queues.findBlocks(site.id()).getFirst();
        assertTrue(active.isInsideFootprint(site.id(), planned.link().x(), planned.link().z()));
        assertFalse(active.isInsideFootprint(site.id(), planned.link().x() + 100, planned.link().z()));
        int minX = queues.findBlocks(site.id()).stream().mapToInt(block -> block.link().x()).min().orElseThrow();
        assertTrue(active.isInsideFootprint(site.id(), minX - 1, planned.link().z(), 2));
        assertFalse(active.isInsideFootprint(site.id(), minX - 3, planned.link().z(), 2));
        List<BlockLink> posts = active.outsidePostCandidates(site.id());
        assertEquals(4, posts.size());
        for (BlockLink post : posts) {
            assertFalse(active.isInsideFootprint(site.id(), post.x(), post.z()));
        }
        BlockLink post = posts.getFirst();
        Location postLocation = new Location(world, post.x() + 0.5, post.y(), post.z() + 0.5);
        int reach = active.horizontalReach(site.id(), postLocation);
        assertTrue(reach >= 8);
        for (ConstructionBlock block : queues.findBlocks(site.id())) {
            double dx = postLocation.getX() - (block.link().x() + 0.5);
            double dz = postLocation.getZ() - (block.link().z() + 0.5);
            assertTrue(dx * dx + dz * dz <= reach * reach);
        }
    }

    @Test
    void guidedStartAutomaticallyAssignsFreeAutoBuilderWithoutFawe() throws Exception {
        Building hut = createBuilderHut();
        BuildSite site = createReadySite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 50, 65, 0, 0));
        BuilderFixture fixture = installBuilders(hut, true, 1);
        int batchCalls = batches.calls;
        try {
            construction.selectSite(player, site);
            construction.start(player, village);

            await(() -> fixture.service().assignmentForSite(site.id()).isPresent() && active.isBuilderActive(site.id()));

            BuilderAssignment assignment = fixture.service().assignmentForSite(site.id()).orElseThrow();
            assertEquals(fixture.workers().getFirst().id(), assignment.workerId());
            assertEquals(assignment.workerId(), fixture.service().assignmentForWorker(assignment.workerId()).orElseThrow().workerId());
            assertTrue(active.hasQueue(site.id()));
            assertEquals(batchCalls, batches.calls);
            assertEquals(32, count(site, ResourceType.HOLZ));
            assertEquals(16, count(site, ResourceType.STEIN));
            boolean namedBuilder = false;
            try {
                while (true) {
                    var message = player.nextComponentMessage();
                    if (message == null) break;
                    String text = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(message);
                    namedBuilder |= text.contains("Autobuilder0 #1 aus Bauhütte #" + hut.id());
                }
            } catch (java.util.NoSuchElementException ignored) {
            }
            assertTrue(namedBuilder);
        } finally {
            fixture.service().close();
        }
    }

    @Test
    void enablingAutoAssignsOldestSitesInWorkerOrderWithoutBypass() throws Exception {
        Building hut = createBuilderHut();
        BuildSite oldest = createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 50, 65, 0, 0));
        BuildSite next = createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), -10, 65, 0, 0));
        BuilderFixture fixture = installBuilders(hut, false, 2);
        int batchCalls = batches.calls;
        try {
            construction.selectSite(player, next);
            construction.startAutomatic(player, village);
            assertTrue(fixture.service().assignmentForSite(oldest.id()).isEmpty());
            assertTrue(fixture.service().assignmentForSite(next.id()).isEmpty());
            assertEquals(batchCalls, batches.calls);

            fixture.service().setAuto(player, village, hut.id(), true, () -> { });
            await(() -> fixture.service().assignmentForSite(oldest.id()).isPresent()
                    && fixture.service().assignmentForSite(next.id()).isPresent());

            assertEquals(fixture.workers().get(0).id(), fixture.service().assignmentForSite(oldest.id()).orElseThrow().workerId());
            assertEquals(fixture.workers().get(1).id(), fixture.service().assignmentForSite(next.id()).orElseThrow().workerId());
            assertTrue(active.isBuilderActive(oldest.id()));
            assertTrue(active.isBuilderActive(next.id()));
            assertEquals(batchCalls, batches.calls);
        } finally {
            fixture.service().close();
        }
    }

    @Test
    void savedOfflineBuilderCompletionAssignsNextWaitingSite() throws Exception {
        Building hut = createBuilderHut();
        BuildSite first = createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 50, 65, 0, 0));
        BuildSite next = createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), -10, 65, 0, 0));
        BuilderFixture fixture = installBuilders(hut, true, 1);
        int batchCalls = batches.calls;
        try {
            UUID responsible = UUID.randomUUID();
            fixture.service().dispatchAutomatic(null, responsible, village, false);
            await(() -> fixture.service().assignmentForSite(first.id()).isPresent());
            assertTrue(fixture.service().assignmentForSite(next.id()).isEmpty());
            BuilderAssignment assignment = fixture.service().assignmentForSite(first.id()).orElseThrow();
            Worker worker = fixture.workers().getFirst();
            org.bukkit.entity.Villager villager = (org.bukkit.entity.Villager) org.bukkit.Bukkit.getEntity(worker.villager());
            assertNotNull(villager);
            int total = active.progress(first.id()).total();
            while (active.progress(first.id()).built() < total) {
                ActiveConstructionService.BuilderStep step = active.builderStep(first.id(), worker.villager());
                assertTrue(step == ActiveConstructionService.BuilderStep.BUILT
                        || step == ActiveConstructionService.BuilderStep.COMPLETE, step::toString);
            }

            fixture.service().completeAssignment(first, worker, villager, assignment);
            await(() -> fixture.service().assignmentForSite(next.id()).isPresent() && !active.hasQueue(first.id())
                    && construction.buildings(village.id()).size() == 2);

            assertEquals(responsible, assignment.assignedBy());
            assertEquals(worker.id(), fixture.service().assignmentForSite(next.id()).orElseThrow().workerId());
            assertTrue(active.isBuilderActive(next.id()));
            assertTrue(fixture.service().assignmentForSite(first.id()).isEmpty());
            assertEquals(2, construction.buildings(village.id()).size());
            assertEquals(0, count(first, ResourceType.HOLZ));
            assertEquals(0, count(first, ResourceType.STEIN));
            assertEquals(batchCalls, batches.calls);
        } finally {
            fixture.service().close();
        }
    }

    @Test
    void explicitFaweDoesNotAutoAssignNpc() throws Exception {
        Building hut = createBuilderHut();
        BuildSite site = createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 50, 65, 0, 0));
        BuilderFixture fixture = installBuilders(hut, true, 1);
        try {
            player.addAttachment(plugin, "blocklords.fawe", true);
            construction.selectSite(player, site);
            construction.startFaweAutomatic(player, village);
            await(() -> construction.buildings(village.id()).size() == 2);

            assertTrue(fixture.service().assignmentForSite(site.id()).isEmpty());
            assertTrue(fixture.service().assignmentForWorker(fixture.workers().getFirst().id()).isEmpty());
            assertFalse(active.hasQueue(site.id()));
        } finally {
            fixture.service().close();
        }
    }

    @Test
    void sleepingBuilderSkipsPathWorkAndResumesAfterWake() throws Exception {
        Building hut = createBuilderHut();
        BuildSite site = createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 50, 65, 0, 0));
        BuilderFixture fixture = installBuilders(hut, true, 1);
        int batchCalls = batches.calls;
        try {
            fixture.service().dispatchAutomatic(null, UUID.randomUUID(), village, false);
            await(() -> fixture.service().assignmentForSite(site.id()).isPresent() && active.isBuilderActive(site.id()));
            Worker worker = fixture.workers().getFirst();
            fixture.sleeping().set(true);

            for (int index = 0; index < 120; index++) fixture.service().tick();

            assertEquals(BuilderService.Status.SCHLAEFT, fixture.service().status(worker.id()));
            assertTrue(fixture.service().statusLabel(worker.id()).contains("Schläft"));
            assertTrue(active.isBuilderActive(site.id()));
            assertTrue(fixture.service().assignmentForSite(site.id()).isPresent());
            assertEquals(0, active.progress(site.id()).built());
            assertEquals(32, count(site, ResourceType.HOLZ));
            assertEquals(16, count(site, ResourceType.STEIN));
            assertEquals(batchCalls, batches.calls);

            fixture.sleeping().set(false);
            assertEquals(ActiveConstructionService.BuilderStep.BUILT, active.builderStep(site.id(), worker.villager()));
            assertEquals(1, active.progress(site.id()).built());
            assertTrue(active.isBuilderActive(site.id()));
            assertTrue(fixture.service().assignmentForSite(site.id()).isPresent());

            fixture.service().setAuto(player, village, hut.id(), false, () -> { });
            await(() -> !fixture.service().autoEnabled(hut.id()));
            fixture.sleeping().set(true);
            fixture.service().tick();
            assertEquals(BuilderService.Status.PAUSIERT, fixture.service().status(worker.id()));
            assertFalse(active.isBuilderActive(site.id()));
        } catch (org.opentest4j.TestAbortedException exception) {
            throw new AssertionError("Schlaftest wurde durch MockBukkit abgebrochen", exception);
        } finally {
            fixture.service().close();
        }
    }

    private Building createBuilderHut() throws Exception {
        village = villageRepository.addXp(village.id(), VillageRepository.xpForNextLevel(village.level()));
        villages.updateVillage(village);
        createPausedSite(BlueprintType.BAUHUETTE, new BuildLocation(world.getUID(), 20, 65, 0, 0));
        active.startAutomatic(player, village);
        await(() -> construction.buildings(village.id()).size() == 1);
        return construction.buildings(village.id()).getFirst();
    }

    private BuilderFixture installBuilders(Building hut, boolean auto, int count) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        BlockLordsConfig testSettings = new BlockLordsConfig(yaml);
        AuditService testAudit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("automatic-builder-test"), () -> testSettings));
        ResidentRepository residentRepository = new ResidentRepository(database);
        List<UUID> villagers = new java.util.ArrayList<>();
        for (int index = 0; index < count; index++) {
            UUID villager = world.spawn(new Location(world, 0, 65, 0), org.bukkit.entity.Villager.class).getUniqueId();
            villagers.add(villager);
            residentRepository.touchAll(village.id(), List.of(new Resident(village.id(), villager,
                    Resident.Status.CONFIRMED, true, new BlockLink(world.getUID(), 0, 64, 0),
                    new BlockLink(world.getUID(), 0, 64, 0), 1, 1, "Autobuilder" + index, index + 1, false)));
        }
        ResidentService residents = new ResidentService(plugin, () -> testSettings, residentRepository,
                villages, tasks, testAudit);
        residents.loadInitial(villages.all());
        WorkerRepository workerRepository = new WorkerRepository(database);
        List<Worker> assignedWorkers = new java.util.ArrayList<>();
        for (UUID villager : villagers) {
            assignedWorkers.add(workerRepository.assign(village.id(), villager, hut.id(), Worker.Job.BUILDER));
        }
        WorkerService workerService = new WorkerService(workerRepository, new StorageRepository(database), construction,
                villages, residents, tasks, testAudit, () -> testSettings);
        workerService.loadInitial(villages.all());
        BuilderWorkplaceRepository workplaceRepository = new BuilderWorkplaceRepository(database);
        workplaceRepository.setAuto(hut.id(), auto, player.getUniqueId());
        java.util.concurrent.atomic.AtomicBoolean sleeping = new java.util.concurrent.atomic.AtomicBoolean();
        BuilderService builderService = new BuilderService(plugin, () -> testSettings, new BuilderAssignmentRepository(database),
                workplaceRepository, workerService, residents, construction, active, villages, testAudit, tasks,
                villager -> sleeping.get(), new PathControlStub());
        builderService.loadInitial();
        construction.setBuilderService(builderService);
        return new BuilderFixture(builderService, List.copyOf(assignedWorkers), sleeping);
    }

    private static final class PathControlStub implements BuilderService.PathControl {
        private boolean hasPath;

        public boolean hasPath(org.bukkit.entity.Villager villager) {
            return hasPath;
        }

        public boolean moveTo(org.bukkit.entity.Villager villager, Location target) {
            hasPath = true;
            return true;
        }

        public void stop(org.bukkit.entity.Villager villager) {
            hasPath = false;
        }
    }

    private record BuilderFixture(BuilderService service, List<Worker> workers,
                                  java.util.concurrent.atomic.AtomicBoolean sleeping) {
    }

    private BuildSite createReadySite() throws Exception {
        return createReadySite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 6, 65, 0, 0));
    }

    private BuildSite createReadySite(BlueprintType type, BuildLocation origin) throws Exception {
        world.loadChunk(origin.x() >> 4, origin.z() >> 4);
        assertTrue(construction.previewAt(player, village, type, origin));
        assertTrue(construction.confirmPreview(player));
        await(() -> construction.sites(village.id()).stream().anyMatch(candidate ->
                candidate.location().x() == origin.x() && candidate.location().z() == origin.z()));
        BuildSite site = construction.sites(village.id()).stream().filter(candidate ->
                candidate.location().x() == origin.x() && candidate.location().z() == origin.z()).findFirst().orElseThrow();
        Chest chest = construction.chestFor(site);
        site.required().forEach((resource, amount) -> chest.getInventory().addItem(new ItemStack(resource.canonicalItem(), amount)));
        constructionRepository.reconcileFromChest(site.id(), site.required());
        construction.refresh(village.id());
        await(() -> construction.sites(village.id()).stream().anyMatch(candidate -> candidate.id() == site.id()
                && candidate.complete()));
        return construction.sites(village.id()).stream().filter(candidate -> candidate.id() == site.id())
                .findFirst().orElseThrow();
    }

    private BuildSite createPausedSite() throws Exception {
        return createPausedSite(BlueprintType.RATHAUS, new BuildLocation(world.getUID(), 6, 65, 0, 0));
    }

    private BuildSite createPausedSite(BlueprintType type, BuildLocation origin) throws Exception {
        BuildSite site = createReadySite(type, origin);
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

    private BlockPlaceEvent place(PlayerMock actor, Block block, BlockData data) {
        var previous = block.getState();
        block.setBlockData(data, false);
        return new BlockPlaceEvent(block, previous, block.getRelative(0, -1, 0),
                new ItemStack(data.getMaterial()), actor, true, EquipmentSlot.HAND);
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
        private int calls;
        private boolean defer;
        private final List<Runnable> pending = new java.util.ArrayList<>();

        @Override
        public void pasteBatch(List<WorldBlock> blocks, java.util.function.Consumer<Integer> success,
                               java.util.function.Consumer<Throwable> failure) {
            calls++;
            Runnable complete = () -> {
                for (WorldBlock block : blocks) {
                    world.getBlockAt(block.location().x(), block.location().y(), block.location().z())
                            .setBlockData(block.data());
                }
                success.accept(blocks.size());
            };
            if (defer) pending.add(complete);
            else complete.run();
        }

        private void completeNextBatch() {
            assertFalse(pending.isEmpty());
            pending.removeFirst().run();
        }
    }
}
