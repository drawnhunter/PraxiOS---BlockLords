package eu.praxios.blocklords.model;

import org.bukkit.Location;

import java.util.List;
import java.util.UUID;

public record ChunkKey(UUID world, int chunkX, int chunkZ) {
    public static ChunkKey of(UUID world, int blockX, int blockZ) {
        return new ChunkKey(world, Math.floorDiv(blockX, 16), Math.floorDiv(blockZ, 16));
    }

    public static ChunkKey at(Location location) {
        if (location.getWorld() == null) throw new IllegalArgumentException("Die Position hat keine Welt.");
        return of(location.getWorld().getUID(), location.getBlockX(), location.getBlockZ());
    }

    public ChunkKey relative(int dx, int dz) {
        return new ChunkKey(world, chunkX + dx, chunkZ + dz);
    }

    public boolean adjacentTo(ChunkKey other) {
        return world.equals(other.world) && Math.abs((long) chunkX - other.chunkX)
                + Math.abs((long) chunkZ - other.chunkZ) == 1;
    }

    public List<ChunkKey> neighbors() {
        return List.of(relative(1, 0), relative(-1, 0), relative(0, 1), relative(0, -1));
    }

    public int minBlockX() { return chunkX * 16; }
    public int minBlockZ() { return chunkZ * 16; }
}
