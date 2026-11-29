package eu.praxios.blocklords.model;

import java.util.UUID;

public record ChatPreference(UUID playerId, long villageId, long updatedAt) {
}
