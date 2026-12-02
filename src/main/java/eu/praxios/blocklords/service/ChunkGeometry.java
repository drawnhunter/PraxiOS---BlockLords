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

    public static BuildLocation rotateAroundCenter(BlueprintType type, BuildLocation location, int rotation,
                                                   BlueprintCatalog blueprints) {
        var blocks = blueprints.blocks(type);
        int minX = blocks.stream().mapToInt(block -> block.x()).min().orElseThrow();
        int maxX = blocks.stream().mapToInt(block -> block.x()).max().orElseThrow();
        int minZ = blocks.stream().mapToInt(block -> block.z()).min().orElseThrow();
        int maxZ = blocks.stream().mapToInt(block -> block.z()).max().orElseThrow();
        int pivotX = blueprints.metadata(type).map(metadata -> metadata.rotationCenter().get(0))
                .orElseGet(() -> Math.floorDiv(minX + maxX, 2));
        int pivotZ = blueprints.metadata(type).map(metadata -> metadata.rotationCenter().get(2))
                .orElseGet(() -> Math.floorDiv(minZ + maxZ, 2));
        int[] previous = rotate(pivotX, pivotZ, location.rotation());
        int[] next = rotate(pivotX, pivotZ, rotation);
        return new BuildLocation(location.world(), location.x() + previous[0] - next[0], location.y(),
                location.z() + previous[1] - next[1], rotation);
    }

    public static boolean intersects(ChunkKey chunk, BlueprintType type, BuildLocation location) {
        return intersects(chunk, type, location, BlueprintCatalog.legacy());
    }

    public static boolean intersects(ChunkKey chunk, BlueprintType type, BuildLocation location,
                                     BlueprintCatalog blueprints) {
        return intersects(chunk, type, blueprints.version(type), location, blueprints);
    }

    public static boolean intersects(ChunkKey chunk, BlueprintType type, String blueprintVersion,
                                     BuildLocation location, BlueprintCatalog blueprints) {
        if (!chunk.world().equals(location.world())) return false;
        return blueprints.blocks(type, blueprintVersion).stream().anyMatch(offset -> {
            int[] rotated = rotate(offset.x(), offset.z(), location.rotation());
            ChunkKey occupied = ChunkKey.of(location.world(), location.x() + rotated[0], location.z() + rotated[1]);
            return occupied.equals(chunk);
        });
    }
}
