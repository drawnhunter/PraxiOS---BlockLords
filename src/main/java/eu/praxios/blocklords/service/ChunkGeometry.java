package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.BuildLocation;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.ChunkKey;

public final class ChunkGeometry {
    private ChunkGeometry() {
    }

    public static int[] rotate(int x, int z, int rotation) {
        return switch (Math.floorMod(rotation, 360)) {
            case 90 -> new int[]{-z, x};
            case 180 -> new int[]{-x, -z};
            case 270 -> new int[]{z, -x};
            default -> new int[]{x, z};
        };
    }

    public static boolean intersects(ChunkKey chunk, BlueprintType type, BuildLocation location) {
        return intersects(chunk, type, location, BlueprintCatalog.legacy());
    }

    public static boolean intersects(ChunkKey chunk, BlueprintType type, BuildLocation location,
                                     BlueprintCatalog blueprints) {
        if (!chunk.world().equals(location.world())) return false;
        return blueprints.blocks(type).stream().anyMatch(offset -> {
            int[] rotated = rotate(offset.x(), offset.z(), location.rotation());
            ChunkKey occupied = ChunkKey.of(location.world(), location.x() + rotated[0], location.z() + rotated[1]);
            return occupied.equals(chunk);
        });
    }
}
