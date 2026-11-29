package eu.praxios.blocklords.model;

import java.util.UUID;

public record MemberInvitation(
        long id,
        long villageId,
        UUID playerId,
        UUID invitedBy,
        Role role,
        Status status,
        long createdAt,
        Long decidedAt) {

    public enum Status {
        PENDING,
        ACCEPTED,
        DECLINED,
        REVOKED
    }
}
