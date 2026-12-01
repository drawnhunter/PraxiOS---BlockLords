package eu.praxios.blocklords.model;

import java.util.UUID;

public record BuilderAssignment(long siteId, long workerId, UUID assignedBy, long assignedAt) {
}
