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

    public String version(BlueprintType type) {
        BlueprintDefinition definition = definitions.get(type);
        return definition == null || definition.metadata() == null
                ? BlueprintMetadata.LEGACY_VERSION : definition.metadata().version();
    }

    public java.util.List<OffsetBlock> blocks(BlueprintType type) {
        return blocks(type, version(type));
    }

    public java.util.List<OffsetBlock> blocks(BlueprintType type, String version) {
        BlueprintDefinition definition = definitions.get(type);
        if (definition != null && definition.metadata() == null && BlueprintMetadata.LEGACY_VERSION.equals(version)) {
            return definition.blocks();
        }
        if (definition != null && definition.metadata() != null && definition.metadata().version().equals(version)) {
            return definition.blocks();
        }
        if (BlueprintMetadata.LEGACY_VERSION.equals(version)) return BlueprintBlocks.blocks(type);
        throw new IllegalArgumentException("Unbekannte Bauplanversion " + type + " / " + version);
    }

    public Optional<BlueprintMetadata> metadata(BlueprintType type) {
        return metadata(type, version(type));
    }

    public Optional<BlueprintMetadata> metadata(BlueprintType type, String version) {
        BlueprintDefinition definition = definitions.get(type);
        if (definition != null && definition.metadata() != null && definition.metadata().version().equals(version)) {
            return Optional.of(definition.metadata());
        }
        if (BlueprintMetadata.LEGACY_VERSION.equals(version)) return Optional.empty();
        throw new IllegalArgumentException("Unbekannte Bauplanversion " + type + " / " + version);
    }

    public OffsetBlock entrance(BlueprintType type) {
        return entrance(type, version(type));
    }

    public OffsetBlock entrance(BlueprintType type, String version) {
        return metadata(type, version).map(BlueprintMetadata::entrance).orElseGet(() -> blocks(type, version).stream()
                .filter(offset -> offset.data() instanceof Door door && door.getHalf() == Door.Half.BOTTOM)
                .findFirst().orElseThrow());
    }

    public OffsetBlock builderChest(BlueprintType type) {
        return builderChest(type, version(type));
    }

    public OffsetBlock builderChest(BlueprintType type, String version) {
        return metadata(type, version).map(BlueprintMetadata::builderChest).orElse(new OffsetBlock(2, 1, 3, null));
    }

    public OffsetBlock jobSite(BlueprintType type, Material material) {
        return jobSite(type, version(type), material);
    }

    public OffsetBlock jobSite(BlueprintType type, String version, Material material) {
        return metadata(type, version).map(BlueprintMetadata::jobSite).orElseGet(() -> blocks(type, version).stream()
                .filter(offset -> offset.data().getMaterial() == material).findFirst().orElseThrow());
    }
}
