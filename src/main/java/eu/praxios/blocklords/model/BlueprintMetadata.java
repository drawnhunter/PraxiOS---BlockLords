package eu.praxios.blocklords.model;

import java.util.List;
import java.util.Map;

public record BlueprintMetadata(List<Integer> size, List<Integer> anchor, List<Integer> rotationCenter,
                                OffsetBlock entrance, OffsetBlock builderChest, OffsetBlock jobSite,
                                List<BedPair> beds, Map<ResourceType, Integer> costs, String buildOrder,
                                String entranceType, String version) {
    public static final String LEGACY_VERSION = "legacy-v1";

    public BlueprintMetadata(List<Integer> size, List<Integer> anchor, List<Integer> rotationCenter,
                             OffsetBlock entrance, OffsetBlock builderChest, OffsetBlock jobSite,
                             List<BedPair> beds, Map<ResourceType, Integer> costs, String buildOrder) {
        this(size, anchor, rotationCenter, entrance, builderChest, jobSite, beds, costs, buildOrder,
                "door", LEGACY_VERSION);
    }

    public BlueprintMetadata {
        size = List.copyOf(size);
        anchor = List.copyOf(anchor);
        rotationCenter = List.copyOf(rotationCenter);
        beds = List.copyOf(beds);
        costs = Map.copyOf(costs);
        if (version == null || version.isBlank()) throw new IllegalArgumentException("Bauplanversion fehlt");
        if (!"door".equals(entranceType) && !"opening".equals(entranceType)) {
            throw new IllegalArgumentException("entrance-type muss door oder opening sein");
        }
    }

    public record BedPair(OffsetBlock head, OffsetBlock foot) {
    }
}
