package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ConstructionQueueRepositoryTest {
    @TempDir Path temp;
    private Database database;
    private ConstructionQueueRepository queues;
    private ConstructionRepository construction;
    private BuildSite site;
    private UUID owner;
    private UUID world;

    @BeforeEach
    void setup() throws Exception {
        MockBukkit.mock();
        database = new Database(temp.resolve("queue.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        MissionRepository missions = new MissionRepository(database, new VillageRepository(database));
        queues = new ConstructionQueueRepository(database, missions);
        construction = new ConstructionRepository(database, missions);
        owner = UUID.randomUUID();
        world = UUID.randomUUID();
        var village = new VillageRepository(database).createVillage("Queue", owner,
                new ClaimRegion(world, 0, 64, 0, 48), 4, 20, false, 21);
        site = construction.createSite(village.id(), BlueprintType.RATHAUS,
                new BuildLocation(world, 0, 64, 0, 0), owner, null);
        construction.reconcileFromChest(site.id(), site.required());
    }

    @AfterEach
    void close() throws Exception {
        if (database != null) database.close();
        MockBukkit.unmock();
    }

    @Test
    void initializesQueueAndBaseline() throws Exception {
        queues.initialize(site.id(), List.of(block(0)), Map.of(ResourceType.HOLZ, 32, ResourceType.STEIN, 16));

        assertEquals(BuildSite.Status.BUILDING, construction.findSite(site.id()).orElseThrow().status());
        assertEquals(1, queues.findBlocks(site.id()).size());
        assertEquals(ConstructionBlock.State.OPEN, queues.findBlocks(site.id()).getFirst().state());
        assertEquals(Map.of(ResourceType.HOLZ, 32, ResourceType.STEIN, 16), queues.baseline(site.id()));
        assertEquals(List.of(site.id()), queues.activeSiteIds());
    }

    @Test
    void reservesOnceAndRecordsManualContributionOnlyOnce() throws Exception {
        queues.initialize(site.id(), List.of(block(0)), Map.of());
        queues.reserve(site.id(), List.of(0), ConstructionBlock.Source.FAWE, owner);
        assertThrows(IllegalStateException.class,
                () -> queues.reserve(site.id(), List.of(0), ConstructionBlock.Source.HAMMER, owner));

        assertTrue(queues.markBuilt(site.id(), 0, ConstructionBlock.Source.MANUAL, owner, ResourceType.HOLZ));
        assertFalse(queues.markBuilt(site.id(), 0, ConstructionBlock.Source.MANUAL, owner, ResourceType.HOLZ));
        assertEquals(1, count("build_site_contributors"));
        assertEquals(1, count("mission_events"));
        assertEquals(ConstructionBlock.State.BUILT, queues.findBlocks(site.id()).getFirst().state());
    }

    @Test
    void completionCascadesQueueAndBaseline() throws Exception {
        queues.initialize(site.id(), List.of(block(0)), Map.of(ResourceType.HOLZ, 32));
        assertTrue(queues.markBuilt(site.id(), 0, ConstructionBlock.Source.FAWE, owner, null));

        construction.completeSite(site.id());

        assertTrue(queues.findBlocks(site.id()).isEmpty());
        assertTrue(queues.baseline(site.id()).isEmpty());
        assertTrue(queues.activeSiteIds().isEmpty());
        assertEquals(1, construction.findBuildings(1).size());
    }

    @Test
    void worldReconcileWithoutActorDoesNotCreateContribution() throws Exception {
        queues.initialize(site.id(), List.of(block(0)), Map.of());

        assertTrue(queues.markBuilt(site.id(), 0, ConstructionBlock.Source.MANUAL, null, ResourceType.HOLZ));

        assertEquals(0, count("build_site_contributors"));
        assertEquals(ConstructionBlock.State.BUILT, queues.findBlocks(site.id()).getFirst().state());
    }

    private ConstructionBlock block(int ordinal) {
        return new ConstructionBlock(ordinal, new BlockLink(world, 0, 64, 0),
                Bukkit.createBlockData(Material.COBBLESTONE), ConstructionBlock.State.OPEN, null, null, false);
    }

    private int count(String table) throws Exception {
        return database.read(connection -> {
            try (var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
                result.next();
                return result.getInt(1);
            }
        });
    }
}
