package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.model.BuilderAssignment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class BuilderAssignmentRepository {
    private final Database database;

    public BuilderAssignmentRepository(Database database) {
        this.database = database;
    }

    public BuilderAssignment assign(long siteId, long workerId, UUID actor) throws Exception {
        return database.inTransaction(connection -> assign(connection, siteId, workerId, actor));
    }

    public Optional<BuilderAssignment> assignAutomatic(long siteId, UUID actor) throws Exception {
        return database.inTransaction(connection -> {
            if (find(connection, "site_id", siteId).isPresent()) return Optional.empty();
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT w.id FROM workers w "
                            + "JOIN build_sites s ON s.id = ? AND s.village_id = w.village_id AND s.status = 'BUILDING' "
                            + "JOIN builder_workplaces p ON p.building_id = w.building_id AND p.auto_enabled = 1 "
                            + "WHERE w.job = 'BUILDER' "
                            + "AND NOT EXISTS (SELECT 1 FROM builder_assignments a WHERE a.worker_id = w.id) "
                            + "ORDER BY w.id LIMIT 1")) {
                statement.setLong(1, siteId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) return Optional.empty();
                    return Optional.of(assign(connection, siteId, result.getLong(1), actor));
                }
            }
        });
    }

    private BuilderAssignment assign(Connection connection, long siteId, long workerId, UUID actor) throws Exception {
        long now = System.currentTimeMillis();
        BuilderAssignment existing = find(connection, "site_id", siteId).orElse(null);
        if (existing == null) existing = find(connection, "worker_id", workerId).orElse(null);
        if (existing != null) {
            if (existing.siteId() == siteId && existing.workerId() == workerId) return existing;
            throw new IllegalStateException("Der Builder oder Auftrag ist bereits anderweitig zugewiesen.");
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO builder_assignments(site_id, worker_id, assigned_by, assigned_at) "
                        + "SELECT s.id, w.id, ?, ? FROM workers w JOIN build_sites s ON s.village_id = w.village_id "
                        + "WHERE w.id = ? AND s.id = ? AND w.job = 'BUILDER' AND s.status = 'BUILDING'")) {
            statement.setString(1, actor.toString());
            statement.setLong(2, now);
            statement.setLong(3, workerId);
            statement.setLong(4, siteId);
            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("Builder und aktive Baustelle müssen zum selben Dorf gehören.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Builder oder Auftrag ist bereits zugewiesen.", exception);
        }
        return new BuilderAssignment(siteId, workerId, actor, now);
    }

    public Optional<BuilderAssignment> findSite(long siteId) throws Exception {
        return database.read(connection -> find(connection, "site_id", siteId));
    }

    public Optional<BuilderAssignment> findWorker(long workerId) throws Exception {
        return database.read(connection -> find(connection, "worker_id", workerId));
    }

    public List<BuilderAssignment> forBuilding(long buildingId) throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT a.* FROM builder_assignments a JOIN workers w ON w.id = a.worker_id "
                            + "WHERE w.building_id = ? ORDER BY a.site_id")) {
                statement.setLong(1, buildingId);
                try (ResultSet result = statement.executeQuery()) {
                    return readAll(result);
                }
            }
        });
    }

    public List<BuilderAssignment> all() throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM builder_assignments ORDER BY site_id");
                 ResultSet result = statement.executeQuery()) {
                return readAll(result);
            }
        });
    }

    public boolean removeSite(long siteId) throws Exception {
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM builder_assignments WHERE site_id = ?")) {
                statement.setLong(1, siteId);
                return statement.executeUpdate() == 1;
            }
        });
    }

    private Optional<BuilderAssignment> find(Connection connection, String column, long value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM builder_assignments WHERE " + column + " = ?")) {
            statement.setLong(1, value);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return Optional.empty();
                return Optional.of(read(result));
            }
        }
    }

    private List<BuilderAssignment> readAll(ResultSet result) throws SQLException {
        List<BuilderAssignment> assignments = new ArrayList<>();
        while (result.next()) assignments.add(read(result));
        return List.copyOf(assignments);
    }

    private BuilderAssignment read(ResultSet result) throws SQLException {
        return new BuilderAssignment(result.getLong("site_id"), result.getLong("worker_id"),
                UUID.fromString(result.getString("assigned_by")), result.getLong("assigned_at"));
    }
}
