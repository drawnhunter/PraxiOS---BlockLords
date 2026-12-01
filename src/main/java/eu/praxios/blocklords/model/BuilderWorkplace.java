package eu.praxios.blocklords.model;

import java.util.UUID;

public record BuilderWorkplace(long buildingId, boolean autoEnabled, UUID updatedBy, long updatedAt) {
}
