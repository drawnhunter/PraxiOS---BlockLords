package eu.praxios.blocklords.database;

import eu.praxios.blocklords.model.BlockLink;
import eu.praxios.blocklords.model.BlueprintMetadata;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.BuildLocation;
import eu.praxios.blocklords.model.BuildSite;
import eu.praxios.blocklords.model.ResourceType;

import java.sql.Statement;
import java.util.Map;
import java.util.UUID;

final class LegacyConstructionFixtures {
    private LegacyConstructionFixtures() {
    }

    static BuildSite createReadySite(Database database, long villageId, BlueprintType type,
                                     BuildLocation location, UUID creator) throws Exception {
        return database.inTransaction(connection -> {
            long id;
            try (var statement = connection.prepareStatement(
                    "INSERT INTO build_sites(village_id, type, world_uuid, x, y, z, rotation, status, created_by, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, 'READY', ?, 1)", Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, villageId);
                statement.setString(2, type.name());
                statement.setString(3, location.world().toString());
                statement.setInt(4, location.x());
                statement.setInt(5, location.y());
                statement.setInt(6, location.z());
                statement.setInt(7, location.rotation());
                statement.setString(8, creator.toString());
                statement.executeUpdate();
                try (var keys = statement.getGeneratedKeys()) {
                    keys.next();
                    id = keys.getLong(1);
                }
            }
            try (var statement = connection.prepareStatement(
                    "INSERT INTO build_site_resources(site_id, resource, required, contributed) VALUES (?, ?, ?, 0)")) {
                for (var entry : type.cost().entrySet()) {
                    statement.setLong(1, id);
                    statement.setString(2, entry.getKey().name());
                    statement.setInt(3, entry.getValue());
                    statement.addBatch();
                }
                statement.executeBatch();
            }
            return new BuildSite(id, villageId, type, location, BuildSite.Status.READY, creator, 1L,
                    type.cost(), Map.of(), (BlockLink) null, BlueprintMetadata.LEGACY_VERSION);
        });
    }
}
