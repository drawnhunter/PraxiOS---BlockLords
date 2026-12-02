package eu.praxios.blocklords.database;

import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.ResourceType;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.ResearchRepository;
import eu.praxios.blocklords.repository.StorageRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ResearchRepositoryTest {
    @TempDir Path temp;

    @Test
    void startWithCostIsAtomicOnDuplicateAndInsufficientFunds() throws Exception {
        try (Database database = new Database(temp.resolve("research.db"))) {
            new MigrationRunner(database, Logger.getLogger("test")).migrate();
            VillageRepository villages = new VillageRepository(database);
            UUID owner = UUID.randomUUID();
            Village village = villages.createVillage("Forschungsdorf", owner,
                    new ClaimRegion(UUID.randomUUID(), 0, 64, 0, 48), 4, 20, false, 21);
            Village empty = villages.createVillage("Leeres Forschungsdorf", UUID.randomUUID(),
                    new ClaimRegion(UUID.randomUUID(), 0, 64, 0, 48), 4, 20, false, 21);
            StorageRepository storage = new StorageRepository(database);
            Map<ResourceType, Integer> cost = Map.of(ResourceType.HOLZ, 32, ResourceType.STEIN, 16,
                    ResourceType.SMARAGD, 8);
            storage.deposit(village.id(), owner, ResourceType.HOLZ, 64, 1_728);
            storage.deposit(village.id(), owner, ResourceType.STEIN, 32, 1_728);
            storage.deposit(village.id(), owner, ResourceType.SMARAGD, 16, 1_728);
            ResearchRepository research = new ResearchRepository(database);
            research.startWithCost(village.id(), "WOHNHAUS_II", 300_000L, cost, owner, storage);
            assertEquals(32, storage.balances(village.id()).get(ResourceType.HOLZ));
            assertEquals(16, storage.balances(village.id()).get(ResourceType.STEIN));
            assertEquals(8, storage.balances(village.id()).get(ResourceType.SMARAGD));
            int transactions = transactionCount(database, village.id());

            assertThrows(IllegalStateException.class,
                    () -> research.startWithCost(village.id(), "WOHNHAUS_II", 300_000L, cost, owner, storage));
            assertEquals(32, storage.balances(village.id()).get(ResourceType.HOLZ));
            assertEquals(16, storage.balances(village.id()).get(ResourceType.STEIN));
            assertEquals(8, storage.balances(village.id()).get(ResourceType.SMARAGD));
            assertEquals(transactions, transactionCount(database, village.id()));
            assertEquals(1, research.find(village.id()).size());

            assertThrows(IllegalStateException.class,
                    () -> research.startWithCost(empty.id(), "FARM_II", 300_000L, cost, owner, storage));
            assertTrue(research.find(empty.id()).isEmpty());
            assertEquals(0, transactionCount(database, empty.id()));
        }
    }

    private int transactionCount(Database database, long villageId) throws Exception {
        return database.read(connection -> {
            try (var statement = connection.prepareStatement("SELECT COUNT(*) FROM storage_transactions WHERE village_id=?")) {
                statement.setLong(1, villageId);
                try (var result = statement.executeQuery()) {
                    result.next();
                    return result.getInt(1);
                }
            }
        });
    }
}
