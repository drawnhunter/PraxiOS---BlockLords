package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.BlueprintDefinition;
import eu.praxios.blocklords.model.BlueprintMetadata;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.OffsetBlock;
import org.bukkit.Material;
import org.bukkit.block.data.type.Door;

import java.util.Map;
import java.util.Optional;

public final class BlueprintCatalog {
    private final Map<BlueprintType, BlueprintDefinition> definitions;

    public BlueprintCatalog(Map<BlueprintType, BlueprintDefinition> definitions) {
        this.definitions = Map.copyOf(definitions);
    }

    public static BlueprintCatalog legacy() {
        return new BlueprintCatalog(Map.of());
    }

    public java.util.List<OffsetBlock> blocks(BlueprintType type) {
        BlueprintDefinition definition = definitions.get(type);
        return definition == null ? BlueprintBlocks.blocks(type) : definition.blocks();
    }

    public Optional<BlueprintMetadata> metadata(BlueprintType type) {
        BlueprintDefinition definition = definitions.get(type);
        return definition == null ? Optional.empty() : Optional.ofNullable(definition.metadata());
    }

    public OffsetBlock entrance(BlueprintType type) {
        return metadata(type).map(BlueprintMetadata::entrance).orElseGet(() -> blocks(type).stream()
                .filter(offset -> offset.data() instanceof Door door && door.getHalf() == Door.Half.BOTTOM)
                .findFirst().orElseThrow());
    }

    public OffsetBlock builderChest(BlueprintType type) {
        return metadata(type).map(BlueprintMetadata::builderChest).orElse(new OffsetBlock(2, 1, 3, null));
    }

    public OffsetBlock jobSite(BlueprintType type, Material material) {
        return metadata(type).map(BlueprintMetadata::jobSite).orElseGet(() -> blocks(type).stream()
                .filter(offset -> offset.data().getMaterial() == material).findFirst().orElseThrow());
    }
}
