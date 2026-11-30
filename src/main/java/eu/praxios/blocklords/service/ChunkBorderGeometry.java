package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.ChunkKey;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public final class ChunkBorderGeometry {
    private static final int CHUNK_LENGTH = 16;

    private ChunkBorderGeometry() {
    }

    public static List<BorderSegment> nearby(ChunkKey center, double playerX, double playerZ, double maxDistance,
                                             Function<ChunkKey, Long> owners) {
        int scanRadius = Math.max(1, (int) Math.ceil(maxDistance / CHUNK_LENGTH) + 1);
        double maxDistanceSquared = maxDistance * maxDistance;
        Set<BorderSegment> segments = new HashSet<>();
        for (int dx = -scanRadius; dx <= scanRadius; dx++) {
            for (int dz = -scanRadius; dz <= scanRadius; dz++) {
                ChunkKey chunk = center.relative(dx, dz);
                Long owner = owners.apply(chunk);
                if (owner == null) continue;
                int minX = chunk.minBlockX();
                int minZ = chunk.minBlockZ();
                addBoundary(segments, owners, chunk, owner, -1, 0,
                        new BorderSegment(minX, minZ, minX, minZ + CHUNK_LENGTH), playerX, playerZ, maxDistanceSquared);
                addBoundary(segments, owners, chunk, owner, 1, 0,
                        new BorderSegment(minX + CHUNK_LENGTH, minZ, minX + CHUNK_LENGTH, minZ + CHUNK_LENGTH),
                        playerX, playerZ, maxDistanceSquared);
                addBoundary(segments, owners, chunk, owner, 0, -1,
                        new BorderSegment(minX, minZ, minX + CHUNK_LENGTH, minZ), playerX, playerZ, maxDistanceSquared);
                addBoundary(segments, owners, chunk, owner, 0, 1,
                        new BorderSegment(minX, minZ + CHUNK_LENGTH, minX + CHUNK_LENGTH, minZ + CHUNK_LENGTH),
                        playerX, playerZ, maxDistanceSquared);
            }
        }
        return segments.stream().sorted(Comparator.comparingDouble(
                        (BorderSegment segment) -> segment.distanceSquared(playerX, playerZ))
                .thenComparing(BorderSegment::x1).thenComparing(BorderSegment::z1)
                .thenComparing(BorderSegment::x2).thenComparing(BorderSegment::z2)).toList();
    }

    private static void addBoundary(Set<BorderSegment> segments, Function<ChunkKey, Long> owners, ChunkKey chunk,
                                    Long owner, int dx, int dz, BorderSegment segment, double playerX, double playerZ,
                                    double maxDistanceSquared) {
        if (owner.equals(owners.apply(chunk.relative(dx, dz)))) return;
        if (segment.distanceSquared(playerX, playerZ) <= maxDistanceSquared) segments.add(segment);
    }

    public record BorderSegment(int x1, int z1, int x2, int z2) {
        public BorderSegment {
            if (x2 < x1 || (x2 == x1 && z2 < z1)) {
                int oldX = x1;
                int oldZ = z1;
                x1 = x2;
                z1 = z2;
                x2 = oldX;
                z2 = oldZ;
            }
        }

        public double distanceSquared(double x, double z) {
            double closestX = Math.max(Math.min(x1, x2), Math.min(x, Math.max(x1, x2)));
            double closestZ = Math.max(Math.min(z1, z2), Math.min(z, Math.max(z1, z2)));
            double dx = x - closestX;
            double dz = z - closestZ;
            return dx * dx + dz * dz;
        }
    }
}
