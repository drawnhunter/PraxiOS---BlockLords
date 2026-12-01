package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.model.BlockLink;
import eu.praxios.blocklords.model.ConstructionBlock;
import eu.praxios.blocklords.model.ResourceType;
import org.bukkit.Bukkit;

import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ConstructionQueueRepository {
    private final Database database;
    private final MissionRepository missions;

    public ConstructionQueueRepository(Database database, MissionRepository missions) {
        this.database = database;
        this.missions = missions;
    }

    public void initialize(long siteId, List<ConstructionBlock> blocks, Map<ResourceType, Integer> baseline) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE build_sites SET status = 'BUILDING' WHERE id = ? AND status = 'READY'")) {
                statement.setLong(1, siteId);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalStateException("Baustelle ist nicht bereit oder wird bereits gebaut.");
                }
            }
            long now = System.currentTimeMillis();
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO build_site_blocks(site_id, ordinal, world_uuid, x, y, z, block_data, state, source, "
                            + "actor_uuid, contribution_recorded, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, 'OPEN', NULL, NULL, 0, ?)")) {
                for (ConstructionBlock block : blocks) {
                    statement.setLong(1, siteId);
                    statement.setInt(2, block.ordinal());
                    statement.setString(3, block.link().world().toString());
                    statement.setInt(4, block.link().x());
                    statement.setInt(5, block.link().y());
                    statement.setInt(6, block.link().z());
                    statement.setString(7, block.data().getAsString());
                    statement.setLong(8, now);
                    statement.addBatch();
                }
                statement.executeBatch();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO build_site_material_baseline(site_id, resource, amount) VALUES (?, ?, ?)")) {
                for (var entry : baseline.entrySet()) {
                    statement.setLong(1, siteId);
                    statement.setString(2, entry.getKey().name());
                    statement.setInt(3, entry.getValue());
                    statement.addBatch();
                }
                statement.executeBatch();
            }
            return null;
        });
    }

    public List<ConstructionBlock> findBlocks(long siteId) throws Exception {
        return database.read(connection -> {
            List<ConstructionBlock> blocks = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT * FROM build_site_blocks WHERE site_id = ? ORDER BY ordinal")) {
                statement.setLong(1, siteId);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        blocks.add(new ConstructionBlock(result.getInt("ordinal"),
                                new BlockLink(UUID.fromString(result.getString("world_uuid")), result.getInt("x"),
                                        result.getInt("y"), result.getInt("z")),
                                Bukkit.createBlockData(result.getString("block_data")),
                                ConstructionBlock.State.valueOf(result.getString("state")),
                                result.getString("source") == null ? null
                                        : ConstructionBlock.Source.valueOf(result.getString("source")),
                                result.getString("actor_uuid") == null ? null : UUID.fromString(result.getString("actor_uuid")),
                                result.getInt("contribution_recorded") != 0));
                    }
                }
            }
            return List.copyOf(blocks);
        });
    }

    public Map<ResourceType, Integer> baseline(long siteId) throws Exception {
        return database.read(connection -> {
            Map<ResourceType, Integer> baseline = new EnumMap<>(ResourceType.class);
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT resource, amount FROM build_site_material_baseline WHERE site_id = ?")) {
                statement.setLong(1, siteId);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        baseline.put(ResourceType.valueOf(result.getString(1)), result.getInt(2));
                    }
                }
            }
            return Map.copyOf(baseline);
        });
    }

    public List<Long> activeSiteIds() throws Exception {
        return database.read(connection -> {
            List<Long> ids = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT DISTINCT site_id FROM build_site_blocks ORDER BY site_id")) {
                while (result.next()) ids.add(result.getLong(1));
            }
            return List.copyOf(ids);
        });
    }

    public void reserve(long siteId, List<Integer> ordinals, ConstructionBlock.Source source, UUID actor) throws Exception {
        if (ordinals.isEmpty()) return;
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE build_site_blocks SET state = 'RESERVED', source = ?, actor_uuid = ?, updated_at = ? "
                            + "WHERE site_id = ? AND ordinal = ? AND state IN ('OPEN', 'BLOCKED')")) {
                long now = System.currentTimeMillis();
                for (int ordinal : ordinals) {
                    statement.setString(1, source.name());
                    statement.setString(2, actor == null ? null : actor.toString());
                    statement.setLong(3, now);
                    statement.setLong(4, siteId);
                    statement.setInt(5, ordinal);
                    statement.addBatch();
                }
                int[] updated = statement.executeBatch();
                for (int count : updated) {
                    if (count != 1) throw new IllegalStateException("Blockposition ist bereits reserviert oder verbaut.");
                }
            }
            return null;
        });
    }

    public boolean markBuilt(long siteId, int ordinal, ConstructionBlock.Source source, UUID actor,
                             ResourceType contribution) throws Exception {
        return database.inTransaction(connection -> {
            boolean updated;
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE build_site_blocks SET state = 'BUILT', source = ?, actor_uuid = ?, "
                            + "contribution_recorded = 1, updated_at = ? WHERE site_id = ? AND ordinal = ? AND state <> 'BUILT'")) {
                statement.setString(1, source.name());
                statement.setString(2, actor == null ? null : actor.toString());
                statement.setLong(3, System.currentTimeMillis());
                statement.setLong(4, siteId);
                statement.setInt(5, ordinal);
                updated = statement.executeUpdate() == 1;
            }
            if (!updated || contribution == null || actor == null) return updated;
            long villageId;
            try (PreparedStatement statement = connection.prepareStatement("SELECT village_id FROM build_sites WHERE id = ?")) {
                statement.setLong(1, siteId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalArgumentException("Baustelle existiert nicht.");
                    villageId = result.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO build_site_contributors(site_id, player_uuid, resource, amount, contributed_at) "
                            + "VALUES (?, ?, ?, 1, ?)")) {
                statement.setLong(1, siteId);
                statement.setString(2, actor.toString());
                statement.setString(3, contribution.name());
                statement.setLong(4, System.currentTimeMillis());
                statement.executeUpdate();
            }
            if (missions != null) {
                UUID eventKey = UUID.nameUUIDFromBytes(("build-site:" + siteId + ":" + ordinal)
                        .getBytes(StandardCharsets.UTF_8));
                missions.recordBuildContribution(connection, villageId, actor, contribution, 1, siteId, eventKey);
            }
            return true;
        });
    }

    public void updateState(long siteId, int ordinal, ConstructionBlock.State state,
                            ConstructionBlock.Source source, UUID actor) throws Exception {
        if (state == ConstructionBlock.State.BUILT) throw new IllegalArgumentException("BUILT wird über markBuilt gebucht.");
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE build_site_blocks SET state = ?, source = ?, actor_uuid = ?, updated_at = ? "
                            + "WHERE site_id = ? AND ordinal = ?")) {
                statement.setString(1, state.name());
                statement.setString(2, source == null ? null : source.name());
                statement.setString(3, actor == null ? null : actor.toString());
                statement.setLong(4, System.currentTimeMillis());
                statement.setLong(5, siteId);
                statement.setInt(6, ordinal);
                statement.executeUpdate();
            }
            return null;
        });
    }

    public void release(long siteId, List<Integer> ordinals) throws Exception {
        if (ordinals.isEmpty()) return;
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE build_site_blocks SET state = 'OPEN', source = NULL, actor_uuid = NULL, updated_at = ? "
                            + "WHERE site_id = ? AND ordinal = ? AND state = 'RESERVED'")) {
                long now = System.currentTimeMillis();
                for (int ordinal : ordinals) {
                    statement.setLong(1, now);
                    statement.setLong(2, siteId);
                    statement.setInt(3, ordinal);
                    statement.addBatch();
                }
                statement.executeBatch();
            }
            return null;
        });
    }
}
