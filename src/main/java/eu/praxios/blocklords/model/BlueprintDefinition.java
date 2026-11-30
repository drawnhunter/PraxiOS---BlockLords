package eu.praxios.blocklords.model;

import java.util.List;

public record BlueprintDefinition(BlueprintType type, BlueprintMetadata metadata, List<OffsetBlock> blocks,
                                  String sourceHash) {
    public BlueprintDefinition {
        blocks = List.copyOf(blocks);
    }
}
