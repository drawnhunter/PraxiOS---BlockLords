package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.model.BuilderWorkplace;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BuilderWorkplaceRepository {
    private final Database database;

    public BuilderWorkplaceRepository(Database database) {
        this.database = database;
    }

    public BuilderWorkplace find(long buildingId) throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM builder_workplaces WHERE building_id = ?")) {
                statement.setLong(1, buildingId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) return new BuilderWorkplace(buildingId, false, null, 0);
                    return read(result);
                }
            }
        });
    }

    public Map<Long, BuilderWorkplace> all() throws Exception {
        return database.read(connection -> {
            Map<Long, BuilderWorkplace> workplaces = new HashMap<>();
            try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM builder_workplaces");
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    BuilderWorkplace workplace = read(result);
                    workplaces.put(workplace.buildingId(), workplace);
                }
            }
            return Map.copyOf(workplaces);
        });
    }

    public BuilderWorkplace setAuto(long buildingId, boolean enabled, UUID actor) throws Exception {
        long now = System.currentTimeMillis();
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO builder_workplaces(building_id, auto_enabled, updated_by, updated_at) VALUES (?, ?, ?, ?) "
                            + "ON CONFLICT(building_id) DO UPDATE SET auto_enabled = excluded.auto_enabled, "
                            + "updated_by = excluded.updated_by, updated_at = excluded.updated_at")) {
                statement.setLong(1, buildingId);
                statement.setInt(2, enabled ? 1 : 0);
                statement.setString(3, actor.toString());
                statement.setLong(4, now);
                statement.executeUpdate();
            }
            return new BuilderWorkplace(buildingId, enabled, actor, now);
        });
    }

    public boolean autoEnabledForWorker(long workerId) throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM workers w JOIN builder_workplaces p ON p.building_id = w.building_id "
                            + "WHERE w.id = ? AND p.auto_enabled = 1")) {
                statement.setLong(1, workerId);
                try (ResultSet result = statement.executeQuery()) {
                    return result.next();
                }
            }
        });
    }

    private BuilderWorkplace read(ResultSet result) throws java.sql.SQLException {
        String actor = result.getString("updated_by");
        return new BuilderWorkplace(result.getLong("building_id"), result.getInt("auto_enabled") != 0,
                actor == null ? null : UUID.fromString(actor), result.getLong("updated_at"));
    }
}
