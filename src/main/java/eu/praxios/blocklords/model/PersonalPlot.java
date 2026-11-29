package eu.praxios.blocklords.model;

import java.util.UUID;

public record PersonalPlot(long id, long chunkId, long villageId, UUID owner, ChunkKey key,
                           Status status, long createdAt, Long membershipEndedAt) {
    public static final long DEFAULT_FORMER_ACCESS_MILLIS = 7L * 86_400_000L;

    public boolean retained() {
        return status != Status.RELEASED;
    }

    public Long graceEndsAt(long graceMillis) {
        return membershipEndedAt == null ? null : membershipEndedAt + graceMillis;
    }

    public boolean canCollect(long now, long graceMillis) {
        return status == Status.FORMER && membershipEndedAt != null && now < membershipEndedAt + graceMillis;
    }

    public enum Status { ASSIGNED, FORMER, RELEASED }
}
