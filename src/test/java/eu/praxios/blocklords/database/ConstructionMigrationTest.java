package eu.praxios.blocklords.database;

import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.ConstructionQueueRepository;
import eu.praxios.blocklords.repository.ConstructionRepository;
import eu.praxios.blocklords.repository.VillageRepository;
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
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ConstructionMigrationTest {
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
    void v11DataSurvivesActiveConstructionMigration() throws Exception {
        try (Database database = new Database(temp.resolve("v11-to-v12.db"))) {
            applyV11(database);
            UUID owner = UUID.randomUUID();
            UUID world = UUID.randomUUID();
            var village = new VillageRepository(database).createVillage("Bestand", owner,
                    new ClaimRegion(world, 0, 64, 0, 48), 4, 20, false, 21);
            ConstructionRepository construction = new ConstructionRepository(database);
            BuildSite site = LegacyConstructionFixtures.createReadySite(database, village.id(), BlueprintType.RATHAUS,
                    new BuildLocation(world, 0, 64, 0, 0), owner);

            new MigrationRunner(database, Logger.getLogger("test")).migrate();

            assertEquals(14, database.<Integer>read(connection -> {
                try (Statement statement = connection.createStatement();
                     var result = statement.executeQuery("SELECT MAX(version) FROM schema_migrations")) {
                    result.next();
                    return result.getInt(1);
                }
            }));
            assertEquals(BuildSite.Status.READY, construction.findSite(site.id()).orElseThrow().status());
            assertEquals(BlueprintMetadata.LEGACY_VERSION,
                    construction.findSite(site.id()).orElseThrow().blueprintVersion());
            ConstructionQueueRepository queues = new ConstructionQueueRepository(database, null);
            queues.initialize(site.id(), List.of(new ConstructionBlock(0, new BlockLink(world, 0, 64, 0),
                    Bukkit.createBlockData(Material.COBBLESTONE), ConstructionBlock.State.OPEN, null, null, false)),
                    Map.of(ResourceType.HOLZ, 32));
            assertEquals(1, queues.findBlocks(site.id()).size());
            assertEquals(32, queues.baseline(site.id()).get(ResourceType.HOLZ));
        }
    }

    private void applyV11(Database database) throws Exception {
        database.inTransaction(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE schema_migrations (version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at INTEGER NOT NULL)");
            }
            return null;
        });
        List<String> migrations = List.of("V1__phase1_foundation.sql", "V2__phase2_economy.sql", "V3__residents.sql",
                "V4__placement_sessions.sql", "V5__resident_names.sql", "V6__resident_loss_and_chest_locations.sql",
                "V7__missions.sql", "V8__immigration_and_production_reports.sql", "V9__member_invitations.sql",
                "V10__chat_preferences.sql", "V11__chunk_claims.sql");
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
