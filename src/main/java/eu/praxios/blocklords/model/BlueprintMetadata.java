package eu.praxios.blocklords.model;

import java.util.List;
import java.util.Map;

public record BlueprintMetadata(List<Integer> size, List<Integer> anchor, List<Integer> rotationCenter,
                                OffsetBlock entrance, OffsetBlock builderChest, OffsetBlock jobSite,
                                List<BedPair> beds, Map<ResourceType, Integer> costs, String buildOrder) {
    public BlueprintMetadata {
        size = List.copyOf(size);
        anchor = List.copyOf(anchor);
        rotationCenter = List.copyOf(rotationCenter);
        beds = List.copyOf(beds);
        costs = Map.copyOf(costs);
    }

    public record BedPair(OffsetBlock head, OffsetBlock foot) {
    }
}
