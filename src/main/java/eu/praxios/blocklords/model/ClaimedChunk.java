package eu.praxios.blocklords.model;

public record ClaimedChunk(long id, long villageId, ChunkKey key, long claimedAt, String claimReason) {
}
