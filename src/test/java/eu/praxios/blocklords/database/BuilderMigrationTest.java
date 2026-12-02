package eu.praxios.blocklords.database;

import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class BuilderMigrationTest {
    @TempDir Path temp;

    @BeforeEach
    void setup() {
        MockBukkit.mock();
    }

    @AfterEach
    void close() {
        MockBukkit.unmock();
    }

    @Test
    void v12WorkersIdsAndActiveQueueSurviveBuilderMigration() throws Exception {
        try (Database database = new Database(temp.resolve("v12-to-v13.db"))) {
            applyV12(database);
            UUID owner = UUID.randomUUID();
            UUID world = UUID.randomUUID();
            Village village = new VillageRepository(database).createVillage("Builderbestand", owner,
                    new ClaimRegion(world, 0, 64, 0, 48), 4, 20, false, 21);
            long buildingId = insertBuilding(database, village.id(), world);
            WorkerRepository workerRepository = new WorkerRepository(database);
            Worker farmer = workerRepository.assign(village.id(), UUID.randomUUID(), buildingId, Worker.Job.FARMER);

            ConstructionRepository construction = new ConstructionRepository(database);
            BuildSite site = LegacyConstructionFixtures.createReadySite(database, village.id(), BlueprintType.RATHAUS,
                    new BuildLocation(world, 0, 64, 0, 0), owner);
            ConstructionQueueRepository queues = new ConstructionQueueRepository(database, null);
            queues.initialize(site.id(), List.of(
                    new ConstructionBlock(0, new BlockLink(world, 0, 64, 0),
                            Bukkit.createBlockData(Material.COBBLESTONE), ConstructionBlock.State.OPEN, null, null, false),
                    new ConstructionBlock(1, new BlockLink(world, 1, 64, 0),
                            Bukkit.createBlockData(Material.OAK_PLANKS), ConstructionBlock.State.OPEN, null, null, false)),
                    Map.of(ResourceType.HOLZ, 32));
            queues.reserve(site.id(), List.of(0, 1), ConstructionBlock.Source.FAWE, owner);
            queues.markBuilt(site.id(), 0, ConstructionBlock.Source.FAWE, owner, null);

            List<List<Object>> workersBefore = rows(database, "workers", "id");
            List<List<Object>> blocksBefore = rows(database, "build_site_blocks", "site_id, ordinal");
            long sequenceBefore = sequence(database, "workers");

            new MigrationRunner(database, Logger.getLogger("test")).migrate();

            assertEquals(14, schemaVersion(database));
            assertEquals(BlueprintMetadata.LEGACY_VERSION,
                    construction.findSite(site.id()).orElseThrow().blueprintVersion());
            assertEquals("ok", database.<String>read(connection -> {
                try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery("PRAGMA integrity_check")) {
                    result.next();
                    return result.getString(1);
                }
            }));
            assertTrue(database.<Boolean>read(connection -> {
                try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery("PRAGMA foreign_key_check")) {
                    return !result.next();
                }
            }));
            assertEquals(workersBefore, rows(database, "workers", "id"));
            assertEquals(blocksBefore, rows(database, "build_site_blocks", "site_id, ordinal"));
            assertEquals(sequenceBefore, sequence(database, "workers"));
            assertEquals(0, count(database, "builder_assignments"));
            assertEquals(0, count(database, "builder_workplaces"));

            Worker builder = workerRepository.assign(village.id(), UUID.randomUUID(), buildingId, Worker.Job.BUILDER);
            assertTrue(builder.id() > farmer.id());
            assertTrue(sequence(database, "workers") > sequenceBefore);
            BuilderAssignmentRepository assignments = new BuilderAssignmentRepository(database);
            BuilderAssignment assignment = assignments.assign(site.id(), builder.id(), owner);
            assertEquals(site.id(), assignment.siteId());
            assertTrue(assignments.findWorker(builder.id()).isPresent());
            workerRepository.remove(builder.id());
            assertTrue(assignments.findSite(site.id()).isEmpty());

            BuilderWorkplaceRepository workplaces = new BuilderWorkplaceRepository(database);
            assertFalse(workplaces.find(buildingId).autoEnabled());
            assertTrue(workplaces.setAuto(buildingId, true, owner).autoEnabled());
            assertTrue(workplaces.find(buildingId).autoEnabled());
        }
    }

    @Test
    void automaticAssignmentUsesOnlyFreeEnabledBuildersInSameVillage() throws Exception {
        try (Database database = new Database(temp.resolve("automatic-builder-assignment.db"))) {
            new MigrationRunner(database, Logger.getLogger("test")).migrate();
            VillageRepository villages = new VillageRepository(database);
            UUID owner = UUID.randomUUID();
            UUID world = UUID.randomUUID();
            Village village = villages.createVillage("Autobau", owner,
                    new ClaimRegion(world, 0, 64, 0, 48), 4, 20, false, 21);
            Village other = villages.createVillage("Fremddorf", UUID.randomUUID(),
                    new ClaimRegion(world, 200, 64, 200, 48), 4, 20, false, 21);
            long enabledHut = insertBuilding(database, village.id(), world);
            long disabledHut = insertBuilding(database, village.id(), world);
            long foreignHut = insertBuilding(database, other.id(), world);
            WorkerRepository workers = new WorkerRepository(database);
            Worker first = workers.assign(village.id(), UUID.randomUUID(), enabledHut, Worker.Job.BUILDER);
            Worker second = workers.assign(village.id(), UUID.randomUUID(), enabledHut, Worker.Job.BUILDER);
            Worker busy = workers.assign(village.id(), UUID.randomUUID(), enabledHut, Worker.Job.BUILDER);
            Worker disabled = workers.assign(village.id(), UUID.randomUUID(), disabledHut, Worker.Job.BUILDER);
            workers.assign(other.id(), UUID.randomUUID(), foreignHut, Worker.Job.BUILDER);
            ConstructionRepository construction = new ConstructionRepository(database);
            BuildSite occupied = construction.createSite(village.id(), BlueprintType.RATHAUS,
                    new BuildLocation(world, 0, 64, 0, 0), owner, null);
            BuildSite firstSite = construction.createSite(village.id(), BlueprintType.RATHAUS,
                    new BuildLocation(world, 20, 64, 0, 0), owner, null);
            BuildSite secondSite = construction.createSite(village.id(), BlueprintType.RATHAUS,
                    new BuildLocation(world, 40, 64, 0, 0), owner, null);
            BuildSite waitingSite = construction.createSite(village.id(), BlueprintType.RATHAUS,
                    new BuildLocation(world, 60, 64, 0, 0), owner, null);
            for (BuildSite site : List.of(occupied, firstSite, secondSite, waitingSite)) {
                construction.reconcileFromChest(site.id(), site.required());
                database.inTransaction(connection -> {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE build_sites SET status = 'BUILDING' WHERE id = ?")) {
                        statement.setLong(1, site.id());
                        statement.executeUpdate();
                    }
                    return null;
                });
            }
            BuilderWorkplaceRepository workplaces = new BuilderWorkplaceRepository(database);
            workplaces.setAuto(enabledHut, true, owner);
            workplaces.setAuto(foreignHut, true, owner);
            BuilderAssignmentRepository assignments = new BuilderAssignmentRepository(database);
            assignments.assign(occupied.id(), busy.id(), owner);

            assertEquals(first.id(), assignments.assignAutomatic(firstSite.id(), owner).orElseThrow().workerId());
            assertEquals(second.id(), assignments.assignAutomatic(secondSite.id(), owner).orElseThrow().workerId());
            assertTrue(assignments.assignAutomatic(secondSite.id(), owner).isEmpty());
            assertTrue(assignments.assignAutomatic(waitingSite.id(), owner).isEmpty());
            workplaces.setAuto(disabledHut, true, owner);
            assertEquals(disabled.id(), assignments.assignAutomatic(waitingSite.id(), owner).orElseThrow().workerId());
            assertEquals(4, assignments.all().size());
        }
    }

    private long insertBuilding(Database database, long villageId, UUID world) throws Exception {
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO buildings(village_id, type, level, world_uuid, x, y, z, rotation, created_at) "
                            + "VALUES (?, 'FARM', 1, ?, 20, 65, 20, 0, 1)", Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, villageId);
                statement.setString(2, world.toString());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    return keys.getLong(1);
                }
            }
        });
    }

    private int schemaVersion(Database database) throws Exception {
        return database.read(connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT MAX(version) FROM schema_migrations")) {
                result.next();
                return result.getInt(1);
            }
        });
    }

    private int count(Database database, String table) throws Exception {
        return database.read(connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
                result.next();
                return result.getInt(1);
            }
        });
    }

    private long sequence(Database database, String table) throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("SELECT seq FROM sqlite_sequence WHERE name = ?")) {
                statement.setString(1, table);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) return 0L;
                    return result.getLong(1);
                }
            }
        });
    }

    private List<List<Object>> rows(Database database, String table, String order) throws Exception {
        return database.read(connection -> {
            List<List<Object>> rows = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT * FROM " + table + " ORDER BY " + order)) {
                int columns = result.getMetaData().getColumnCount();
                while (result.next()) {
                    List<Object> row = new ArrayList<>();
                    for (int index = 1; index <= columns; index++) row.add(result.getObject(index));
                    rows.add(row);
                }
            }
            return rows;
        });
    }

    private void applyV12(Database database) throws Exception {
        database.inTransaction(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE schema_migrations (version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at INTEGER NOT NULL)");
            }
            return null;
        });
        List<String> migrations = List.of("V1__phase1_foundation.sql", "V2__phase2_economy.sql", "V3__residents.sql",
                "V4__placement_sessions.sql", "V5__resident_names.sql", "V6__resident_loss_and_chest_locations.sql",
                "V7__missions.sql", "V8__immigration_and_production_reports.sql", "V9__member_invitations.sql",
                "V10__chat_preferences.sql", "V11__chunk_claims.sql", "V12__active_construction.sql");
        for (int index = 0; index < migrations.size(); index++) {
            int version = index + 1;
            String name = migrations.get(index);
            for (String sql : loadStatements(name)) {
                database.inTransaction(connection -> {
                    try (Statement statement = connection.createStatement()) {
                        statement.execute(sql);
                    }
                    return null;
                });
            }
            database.inTransaction(connection -> {
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO schema_migrations(version, name, applied_at) VALUES (?, ?, 1)")) {
                    statement.setInt(1, version);
                    statement.setString(2, name);
                    statement.executeUpdate();
                }
                return null;
            });
        }
    }

    private List<String> loadStatements(String name) throws Exception {
        try (InputStream input = MigrationRunner.class.getResourceAsStream("/db/migration/" + name)) {
            assertNotNull(input);
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return java.util.Arrays.stream(sql.split(";"))
                    .map(candidate -> candidate.lines()
                            .filter(line -> !line.stripLeading().startsWith("--"))
                            .reduce("", (left, right) -> left + "\n" + right).trim())
                    .filter(candidate -> !candidate.isEmpty()).toList();
        }
    }
}
