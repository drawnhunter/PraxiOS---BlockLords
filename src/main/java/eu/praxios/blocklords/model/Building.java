package eu.praxios.blocklords.model;

public record Building(long id, long villageId, BlueprintType type, int level, BuildLocation location, long createdAt,
                       BlockLink chest, String blueprintVersion) {
    public Building(long id, long villageId, BlueprintType type, int level, BuildLocation location, long createdAt,
                    BlockLink chest) {
        this(id, villageId, type, level, location, createdAt, chest, BlueprintMetadata.LEGACY_VERSION);
    }
}
