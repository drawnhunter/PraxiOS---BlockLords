package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.PersonalPlot;
import eu.praxios.blocklords.service.ChunkGeometry;
import eu.praxios.blocklords.service.BlueprintCatalog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PersonalPlotRepository {
    private final Database database;
    private final BlueprintCatalog blueprints;

    public PersonalPlotRepository(Database database) {
        this(database, BlueprintCatalog.legacy());
    }

    public PersonalPlotRepository(Database database, BlueprintCatalog blueprints) {
        this.database = database;
        this.blueprints = blueprints;
    }

    public List<PersonalPlot> findRetained() throws Exception {
        return database.read(connection -> {
            List<PersonalPlot> plots = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT * FROM personal_plots WHERE status<>'RELEASED' ORDER BY id")) {
                while (result.next()) plots.add(map(result));
            }
            return plots;
        });
    }

    public Optional<PersonalPlot> findById(long id) throws Exception {
        return database.read(connection -> findById(connection, id));
    }

    public PersonalPlot assign(long villageId, UUID owner, ChunkKey chunk, int maxPerVillage, long now)
            throws Exception {
        return database.inTransaction(connection -> {
            Long chunkId = claimedChunkId(connection, villageId, chunk);
            if (chunkId == null) throw new IllegalStateException("Dieser Chunk gehört nicht zum Dorf.");
            String role = memberRole(connection, villageId, owner);
            if (role == null || !(role.equals("BUERGER") || role.equals("GEFOLGSMANN"))) {
                throw new IllegalStateException("Nur ein Bürger oder Gefolgsmann dieses Dorfes kann eine Parzelle erhalten.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT bell_x, bell_z FROM villages WHERE id=?")) {
                statement.setLong(1, villageId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalStateException("Das Dorf existiert nicht.");
                    if (ChunkKey.of(chunk.world(), result.getInt(1), result.getInt(2)).equals(chunk)) {
                        throw new IllegalStateException("Der Chunk mit der Dorfglocke kann keine persönliche Parzelle werden.");
                    }
                }
            }
            if (exists(connection, "SELECT 1 FROM personal_plots WHERE chunk_id=? AND status<>'RELEASED'", chunkId)) {
                throw new IllegalStateException("Dieser Chunk ist bereits eine persönliche Parzelle.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM personal_plots WHERE village_id=? AND owner_uuid=? AND status<>'RELEASED'")) {
                statement.setLong(1, villageId);
                statement.setString(2, owner.toString());
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    if (result.getInt(1) >= maxPerVillage) {
                        throw new IllegalStateException("Der Spieler hat bereits eine Parzelle in diesem Dorf.");
                    }
                }
            }
            validateLegacyAndOwnership(connection, chunk, owner);
            validateBuildings(connection, villageId, chunk);
            long id;
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO personal_plots(chunk_id, village_id, owner_uuid, world_uuid, chunk_x, chunk_z, status, created_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 'ASSIGNED', ?)", Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, chunkId);
                statement.setLong(2, villageId);
                statement.setString(3, owner.toString());
                statement.setString(4, chunk.world().toString());
                statement.setInt(5, chunk.chunkX());
                statement.setInt(6, chunk.chunkZ());
                statement.setLong(7, now);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new IllegalStateException("SQLite hat keine Parzellen-ID zurückgegeben.");
                    id = keys.getLong(1);
                }
            }
            return new PersonalPlot(id, chunkId, villageId, owner, chunk, PersonalPlot.Status.ASSIGNED, now, null);
        });
    }

    public void markFormer(Connection connection, long villageId, UUID owner, long now) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE personal_plots SET status='FORMER', membership_ended_at=? "
                        + "WHERE village_id=? AND owner_uuid=? AND status='ASSIGNED'")) {
            statement.setLong(1, now);
            statement.setLong(2, villageId);
            statement.setString(3, owner.toString());
            statement.executeUpdate();
        }
    }

    public void reactivate(Connection connection, long villageId, UUID owner) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE personal_plots SET status='ASSIGNED', membership_ended_at=NULL "
                        + "WHERE village_id=? AND owner_uuid=? AND status='FORMER'")) {
            statement.setLong(1, villageId);
            statement.setString(2, owner.toString());
            statement.executeUpdate();
        }
    }

    public PersonalPlot release(long plotId, UUID landlord, long now, long graceMillis) throws Exception {
        return database.inTransaction(connection -> {
            PersonalPlot plot = findById(connection, plotId).orElseThrow(() ->
                    new IllegalArgumentException("Diese Parzelle existiert nicht."));
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM villages WHERE id=? AND owner_uuid=?")) {
                statement.setLong(1, plot.villageId());
                statement.setString(2, landlord.toString());
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalStateException("Nur der aktuelle Landherr darf die Parzelle freigeben.");
                }
            }
            PersonalPlot.Status target;
            if (plot.status() == PersonalPlot.Status.ASSIGNED) {
                target = PersonalPlot.Status.FORMER;
            } else if (plot.status() == PersonalPlot.Status.FORMER && plot.membershipEndedAt() != null
                    && now >= plot.membershipEndedAt() + graceMillis) {
                target = PersonalPlot.Status.RELEASED;
            } else if (plot.status() == PersonalPlot.Status.FORMER) {
                throw new IllegalStateException("Die Abholfrist ist noch nicht abgelaufen.");
            } else {
                throw new IllegalStateException("Diese Parzelle wurde bereits freigegeben.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE personal_plots SET status=?, membership_ended_at=? WHERE id=?")) {
                statement.setString(1, target.name());
                statement.setLong(2, target == PersonalPlot.Status.FORMER ? now : plot.membershipEndedAt());
                statement.setLong(3, plotId);
                statement.executeUpdate();
            }
            return new PersonalPlot(plot.id(), plot.chunkId(), plot.villageId(), plot.owner(), plot.key(), target,
                    plot.createdAt(), target == PersonalPlot.Status.FORMER ? now : plot.membershipEndedAt());
        });
    }

    private Optional<PersonalPlot> findById(Connection connection, long id) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM personal_plots WHERE id=?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    private Long claimedChunkId(Connection connection, long villageId, ChunkKey chunk) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM village_chunks WHERE village_id=? AND world_uuid=? AND chunk_x=? AND chunk_z=?")) {
            statement.setLong(1, villageId);
            statement.setString(2, chunk.world().toString());
            statement.setInt(3, chunk.chunkX());
            statement.setInt(4, chunk.chunkZ());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong(1) : null;
            }
        }
    }

    private String memberRole(Connection connection, long villageId, UUID owner) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT role FROM members WHERE village_id=? AND player_uuid=?")) {
            statement.setLong(1, villageId);
            statement.setString(2, owner.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        }
    }

    private boolean exists(Connection connection, String sql, long id) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private void validateLegacyAndOwnership(Connection connection, ChunkKey chunk, UUID owner) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM legacy_plots WHERE world_uuid=? AND min_x<=? AND max_x>=? AND min_z<=? AND max_z>=?")) {
            statement.setString(1, chunk.world().toString());
            statement.setInt(2, chunk.minBlockX() + 15);
            statement.setInt(3, chunk.minBlockX());
            statement.setInt(4, chunk.minBlockZ() + 15);
            statement.setInt(5, chunk.minBlockZ());
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) throw new IllegalStateException("Die Parzelle schneidet eine Altparzelle.");
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT owner_uuid FROM block_ownership WHERE world_uuid=? AND x BETWEEN ? AND ? "
                        + "AND z BETWEEN ? AND ? AND owner_uuid<>? LIMIT 1")) {
            statement.setString(1, chunk.world().toString());
            statement.setInt(2, chunk.minBlockX());
            statement.setInt(3, chunk.minBlockX() + 15);
            statement.setInt(4, chunk.minBlockZ());
            statement.setInt(5, chunk.minBlockZ() + 15);
            statement.setString(6, owner.toString());
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) throw new IllegalStateException("Die Parzelle enthält Blöcke eines anderen Spielers.");
            }
        }
    }

    private void validateBuildings(Connection connection, long villageId, ChunkKey chunk) throws Exception {
        for (String table : List.of("buildings", "build_sites")) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT type, x, z, rotation, blueprint_version FROM " + table + " WHERE village_id=?")) {
                statement.setLong(1, villageId);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        var type = eu.praxios.blocklords.model.BlueprintType.valueOf(result.getString("type"));
                        var location = new eu.praxios.blocklords.model.BuildLocation(chunk.world(), result.getInt("x"),
                                0, result.getInt("z"), result.getInt("rotation"));
                        if (ChunkGeometry.intersects(chunk, type, result.getString("blueprint_version"), location, blueprints)) {
                            throw new IllegalStateException("Die Parzelle schneidet ein registriertes Gebäude oder eine Baustelle.");
                        }
                    }
                }
            }
        }
    }

    private PersonalPlot map(ResultSet result) throws Exception {
        Long endedAt = result.getLong("membership_ended_at");
        if (result.wasNull()) endedAt = null;
        return new PersonalPlot(result.getLong("id"), result.getLong("chunk_id"), result.getLong("village_id"),
                UUID.fromString(result.getString("owner_uuid")),
                new ChunkKey(UUID.fromString(result.getString("world_uuid")), result.getInt("chunk_x"),
                        result.getInt("chunk_z")), PersonalPlot.Status.valueOf(result.getString("status")),
                result.getLong("created_at"), endedAt);
    }
}
