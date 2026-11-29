package eu.praxios.blocklords.service;

import eu.praxios.blocklords.command.ClaimCommand;
import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.ResourceType;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.AuditRepository;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.OwnershipRepository;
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
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ChunkClaimServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private TaskRunner tasks;
    private Database database;
    private VillageRepository repository;
    private StorageRepository storage;
    private VillageService villages;
    private ChunkClaimService claims;
    private BlockLordsConfig settings;
    private World world;
    private PlayerMock owner;
    private Village village;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("chunk-claims.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        world = server.addSimpleWorld("world");
        owner = server.addPlayer();
        owner.teleport(new Location(world, 0, 64, 0));
        repository = new VillageRepository(database);
        village = repository.createVillage("Chunkstadt", owner.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 48), 4, 20, false, 21);
        villages = new VillageService(repository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        storage = new StorageRepository(database);
        storage.deposit(village.id(), owner.getUniqueId(), ResourceType.SMARAGD, 100, 1_728);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        settings = new BlockLordsConfig(yaml);
        AuditService audit = new AuditService(new AuditRepository(database), tasks,
                new LogService(Logger.getLogger("test"), () -> settings));
        claims = new ChunkClaimService(plugin, new eu.praxios.blocklords.repository.ChunkClaimRepository(database, storage),
                repository, villages, tasks, audit, () -> settings);
    }

    @AfterEach
    void close() throws Exception {
        tasks.close();
        database.close();
        MockBukkit.unmock();
    }

    @Test
    void foundingCreatesExactly49ChunksIncludingNegativeCoordinates() {
        assertEquals(49, villages.chunkCount(village.id()));
        assertEquals(new ChunkKey(world.getUID(), -1, -1), ChunkKey.of(world.getUID(), -1, -1));
        assertTrue(villages.contains(village.id(), world.getUID(), -48, -48));
        assertFalse(villages.contains(village.id(), world.getUID(), -49, -49));
        assertEquals(village.id(), villages.at(new Location(world, -1, 64, -1)).orElseThrow().id());
        assertTrue(villages.at(new Location(world, 200, 64, 200)).isEmpty());
    }

    @Test
    void confirmationClaimAndConflictsAreAtomic() throws Exception {
        ChunkKey chunk = ChunkKey.of(world.getUID(), 64, 0);
        assertFalse(claims.preview(owner, village, chunk).allowed());
        village = repository.addXp(village.id(), 100);
        villages.updateVillage(village);
        var preview = claims.preview(owner, village, chunk);
        assertTrue(preview.allowed());
        assertEquals(1, preview.cost());

        claims.claim(owner, village, chunk, false, () -> { });
        assertEquals(49, villages.chunkCount(village.id()));
        assertEquals(100, storage.balances(village.id()).get(ResourceType.SMARAGD));
        claims.claim(owner, village, chunk, true, () -> { });
        await(() -> villages.contains(village.id(), world.getUID(), 64, 0));
        assertEquals(50, villages.chunkCount(village.id()));
        assertEquals(99, storage.balances(village.id()).get(ResourceType.SMARAGD));

        claims.claim(owner, village, chunk, true, () -> { });
        PlayerMock stranger = server.addPlayer();
        stranger.teleport(new Location(world, 64, 64, 0));
        claims.claim(stranger, village, ChunkKey.of(world.getUID(), 80, 0), true, () -> { });
        claims.claim(owner, village, ChunkKey.of(world.getUID(), 200, 0), true, () -> { });
        assertEquals(50, villages.chunkCount(village.id()));
        assertEquals(99, storage.balances(village.id()).get(ResourceType.SMARAGD));
    }

    @Test
    void foreignOwnershipDoesNotCreateOrChargeAClaim() throws Exception {
        village = repository.addXp(village.id(), 100);
        villages.updateVillage(village);
        ChunkKey chunk = ChunkKey.of(world.getUID(), 64, 0);
        new OwnershipRepository(database).recordPlacements(List.of(
                new OwnershipRepository.BlockPosition(world.getUID(), 64, 64, 0)), UUID.randomUUID());

        claims.claim(owner, village, chunk, true, () -> { });
        assertEquals(49, villages.chunkCount(village.id()));
        assertEquals(100, storage.balances(village.id()).get(ResourceType.SMARAGD));
    }

    @Test
    void mapConfirmationUsesTheRealClaimService() throws Exception {
        village = repository.addXp(village.id(), 100);
        villages.updateVillage(village);
        owner.teleport(new Location(world, 48, 64, 0));
        UiService ui = new UiService(() -> settings, villages, null, null, tasks,
                null, null, null, null, null, null, null, null, null, null);
        new ClaimCommand(claims, villages, ui).handle(owner, new String[]{"map"});
        assertEquals(54, owner.getOpenInventory().getTopInventory().getSize());
        UiAction claim = action("Chunk beanspruchen");
        assertNotNull(claim);
        claim.action().run();
        UiAction confirm = action("Bestätigen");
        assertNotNull(confirm);
        confirm.action().run();
        await(() -> villages.chunkCount(village.id()) == 50);
        assertEquals(99, storage.balances(village.id()).get(ResourceType.SMARAGD));
    }

    @Test
    void increasingExpansionUsesHigherStageWithoutRetroactiveCharges() throws Exception {
        village = repository.addXp(village.id(), 100);
        villages.updateVillage(village);
        for (int x = 4; x <= 18; x++) {
            ChunkKey chunk = ChunkKey.of(world.getUID(), x * 16, 0);
            claims.claim(owner, village, chunk, true, () -> { });
            int expected = x - 3;
            await(() -> villages.chunkCount(village.id()) == 49 + expected);
        }
        assertEquals(64, villages.chunkCount(village.id()));
        assertEquals(85, storage.balances(village.id()).get(ResourceType.SMARAGD));
        assertFalse(claims.preview(owner, village, ChunkKey.of(world.getUID(), 19 * 16, 0)).allowed());

        village = repository.addXp(village.id(), 350);
        villages.updateVillage(village);
        var preview = claims.preview(owner, village, ChunkKey.of(world.getUID(), 19 * 16, 0));
        assertTrue(preview.allowed());
        assertEquals(2, preview.cost());
        claims.claim(owner, village, ChunkKey.of(world.getUID(), 19 * 16, 0), true, () -> { });
        await(() -> villages.chunkCount(village.id()) == 65);
        assertEquals(83, storage.balances(village.id()).get(ResourceType.SMARAGD));
    }

    private UiAction action(String name) {
        var top = owner.getOpenInventory().getTopInventory();
        if (top == null || !(top.getHolder() instanceof ActionMenuHolder holder)) return null;
        return holder.actions().stream().filter(action -> action.name().startsWith(name)).findFirst().orElse(null);
    }

    private void await(CheckedCondition condition) throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            server.getScheduler().performTicks(1);
            if (condition.getAsBoolean()) return;
            Thread.sleep(25);
        }
        fail("Chunk-Aktion wurde nicht abgeschlossen");
    }

    private interface CheckedCondition {
        boolean getAsBoolean() throws Exception;
    }
}
