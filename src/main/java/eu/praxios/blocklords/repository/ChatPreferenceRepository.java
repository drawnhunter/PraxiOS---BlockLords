package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.model.ChatPreference;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ChatPreferenceRepository {
    private final Database database;

    public ChatPreferenceRepository(Database database) {
        this.database = database;
    }

    public List<ChatPreference> findAll() throws Exception {
        return database.read(connection -> {
            List<ChatPreference> preferences = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT player_uuid, village_id, updated_at FROM player_chat_preferences ORDER BY player_uuid")) {
                while (result.next()) {
                    preferences.add(new ChatPreference(UUID.fromString(result.getString("player_uuid")),
                            result.getLong("village_id"), result.getLong("updated_at")));
                }
            }
            return preferences;
        });
    }

    public ChatPreference save(UUID playerId, long villageId, long now) throws Exception {
        return database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO player_chat_preferences(player_uuid, village_id, updated_at) VALUES (?, ?, ?) "
                            + "ON CONFLICT(player_uuid) DO UPDATE SET village_id=excluded.village_id, updated_at=excluded.updated_at")) {
                statement.setString(1, playerId.toString());
                statement.setLong(2, villageId);
                statement.setLong(3, now);
                statement.executeUpdate();
            }
            return new ChatPreference(playerId, villageId, now);
        });
    }

    public void delete(UUID playerId) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM player_chat_preferences WHERE player_uuid=?")) {
                statement.setString(1, playerId.toString());
                statement.executeUpdate();
            }
            return null;
        });
    }
}
