package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.ClaimedChunk;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.model.ChunkStage;
import eu.praxios.blocklords.model.ResourceType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ChunkClaimRepository {
    private final Database database;
    private final StorageRepository storage;

    public ChunkClaimRepository(Database database) {
        this(database, null);
    }

    public ChunkClaimRepository(Database database, StorageRepository storage) {
        this.database = database;
        this.storage = storage;
    }

    public List<ClaimedChunk> findAll() throws Exception {
        return database.read(connection -> {
            List<ClaimedChunk> chunks = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT * FROM village_chunks ORDER BY id")) {
                while (result.next()) chunks.add(map(result));
            }
            return chunks;
        });
    }

    public boolean available(Connection connection) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name='village_chunks'")) {
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public List<ChunkKey> initialChunks(eu.praxios.blocklords.model.ClaimRegion region, int radius) {
        ChunkKey center = ChunkKey.of(region.world(), region.bellX(), region.bellZ());
        List<ChunkKey> initial = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) initial.add(center.relative(x, z));
        }
        return initial;
    }

    public void initializeVillage(Connection connection, long villageId, ChunkKey center, int radius, long now)
            throws Exception {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                insert(connection, villageId, center.relative(x, z), now, "FOUNDING");
            }
        }
    }

    public int migrateCylinder(Village village, long now) throws Exception {
        return database.inTransaction(connection -> {
            int radius = village.region().radius();
            int minX = Math.floorDiv(village.region().bellX() - radius, 16);
            int maxX = Math.floorDiv(village.region().bellX() + radius, 16);
            int minZ = Math.floorDiv(village.region().bellZ() - radius, 16);
            int maxZ = Math.floorDiv(village.region().bellZ() + radius, 16);
            List<ChunkKey> touched = new ArrayList<>();
            for (int chunkX = minX; chunkX <= maxX; chunkX++) {
                for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
                    if (intersectsCylinder(village, chunkX, chunkZ)) {
                        touched.add(ChunkKey.of(village.region().world(), chunkX * 16, chunkZ * 16));
                    }
                }
            }
            int inserted = 0;
            for (ChunkKey chunk : touched) {
                Long existing = villageId(connection, chunk);
                if (existing != null) {
                    if (existing != village.id()) {
                        throw new IllegalStateException("Chunk-Konflikt bei Migration: " + village.name()
                                + " mit Dorf #" + existing + " bei " + chunk.chunkX() + "/" + chunk.chunkZ());
                    }
                    continue;
                }
                insert(connection, village.id(), chunk, now, "MIGRATION");
                inserted++;
            }
            return inserted;
        });
    }

    public void validateFree(Connection connection, List<ChunkKey> chunks, UUID actor) throws Exception {
        for (ChunkKey chunk : chunks) {
            Long existing = villageId(connection, chunk);
            if (existing != null) {
                throw new ClaimException(ClaimException.Reason.OVERLAP, "Dieser Chunk ist bereits einem Dorf zugeordnet.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT id FROM legacy_plots WHERE world_uuid=? AND min_x<=? AND max_x>=? AND min_z<=? AND max_z>=? "
                            + "AND (owner_uuid IS NULL OR owner_uuid<>?)")) {
                statement.setString(1, chunk.world().toString());
                statement.setInt(2, chunk.minBlockX() + 15);
                statement.setInt(3, chunk.minBlockX());
                statement.setInt(4, chunk.minBlockZ() + 15);
                statement.setInt(5, chunk.minBlockZ());
                statement.setString(6, actor.toString());
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        throw new ClaimException(ClaimException.Reason.ALT_CONFLICT,
                                "Der Chunk schneidet eine geschützte Altparzelle.");
                    }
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
                statement.setString(6, actor.toString());
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        throw new ClaimException(ClaimException.Reason.ALT_CONFLICT,
                                "Der Chunk enthält bereits protokollierte Blöcke eines anderen Spielers.");
                    }
                }
            }
        }
    }

    public Long villageId(Connection connection, ChunkKey chunk) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT village_id FROM village_chunks WHERE world_uuid=? AND chunk_x=? AND chunk_z=?")) {
            statement.setString(1, chunk.world().toString());
            statement.setInt(2, chunk.chunkX());
            statement.setInt(3, chunk.chunkZ());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong(1) : null;
            }
        }
    }

    public int count(Connection connection, long villageId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM village_chunks WHERE village_id=?")) {
            statement.setLong(1, villageId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    public ClaimedChunk claim(long villageId, UUID actor, ChunkKey chunk, List<ChunkStage> stages) throws Exception {
        return database.inTransaction(connection -> {
            int level;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT owner_uuid, level FROM villages WHERE id=?")) {
                statement.setLong(1, villageId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next() || !UUID.fromString(result.getString("owner_uuid")).equals(actor)) {
                        throw new IllegalStateException("Nur der aktuelle Landherr darf diesen Chunk beanspruchen.");
                    }
                    level = result.getInt("level");
                }
            }
            if (villageId(connection, chunk) != null) {
                throw new IllegalStateException("Dieser Chunk ist bereits einem Dorf zugeordnet.");
            }
            int currentCount = count(connection, villageId);
            int limit = ChunkStage.forLevel(stages, level).maxChunks();
            if (currentCount >= limit) throw new IllegalStateException("Das Chunk-Limit für dieses Dorf-Level ist erreicht.");
            boolean connected = false;
            for (ChunkKey neighbor : chunk.neighbors()) {
                Long neighborVillage = villageId(connection, neighbor);
                if (neighborVillage != null && neighborVillage == villageId) {
                    connected = true;
                    break;
                }
            }
            if (!connected) throw new IllegalStateException("Der neue Chunk muss an das bestehende Dorf angrenzen.");
            validateFree(connection, List.of(chunk), actor);
            int price = ChunkStage.forNextChunk(stages, currentCount).emeraldCost();
            if (price > 0 && (storage == null || !storage.consumeCost(connection, villageId, actor,
                    Map.of(ResourceType.SMARAGD, price), "CHUNK_CLAIM"))) {
                throw new IllegalStateException("Nicht genug Smaragde im Dorfvorrat: " + price + " benötigt.");
            }
            return insert(connection, villageId, chunk, System.currentTimeMillis(), "MANUAL");
        });
    }

    public ClaimedChunk insert(Connection connection, long villageId, ChunkKey chunk, long now, String reason)
            throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO village_chunks(village_id, world_uuid, chunk_x, chunk_z, claimed_at, claim_reason) "
                        + "VALUES (?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, villageId);
            statement.setString(2, chunk.world().toString());
            statement.setInt(3, chunk.chunkX());
            statement.setInt(4, chunk.chunkZ());
            statement.setLong(5, now);
            statement.setString(6, reason);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new IllegalStateException("SQLite hat keine Chunk-ID zurückgegeben.");
                return new ClaimedChunk(keys.getLong(1), villageId, chunk, now, reason);
            }
        }
    }

    private boolean intersectsCylinder(Village village, int chunkX, int chunkZ) {
        int minX = chunkX * 16;
        int minZ = chunkZ * 16;
        int closestX = Math.max(minX, Math.min(village.region().bellX(), minX + 15));
        int closestZ = Math.max(minZ, Math.min(village.region().bellZ(), minZ + 15));
        long dx = (long) village.region().bellX() - closestX;
        long dz = (long) village.region().bellZ() - closestZ;
        long radius = village.region().radius();
        return dx * dx + dz * dz <= radius * radius;
    }

    private ClaimedChunk map(ResultSet result) throws Exception {
        return new ClaimedChunk(result.getLong("id"), result.getLong("village_id"),
                new ChunkKey(UUID.fromString(result.getString("world_uuid")),
                        result.getInt("chunk_x"), result.getInt("chunk_z")),
                result.getLong("claimed_at"), result.getString("claim_reason"));
    }
}
