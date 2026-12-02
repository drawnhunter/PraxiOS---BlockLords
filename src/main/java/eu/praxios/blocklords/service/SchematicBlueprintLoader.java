package eu.praxios.blocklords.service;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.math.BlockVector3;
import eu.praxios.blocklords.model.BlueprintDefinition;
import eu.praxios.blocklords.model.BlueprintMetadata;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.OffsetBlock;
import eu.praxios.blocklords.model.ResourceType;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Door;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public final class SchematicBlueprintLoader {
    private final JavaPlugin plugin;
    private final Path root;
    private final Logger logger;
    private final java.util.function.Function<String, org.bukkit.block.data.BlockData> blockData;

    public SchematicBlueprintLoader(JavaPlugin plugin) {
        this(plugin, plugin.getDataFolder().toPath().resolve("blueprints"), plugin.getLogger(),
                org.bukkit.Bukkit::createBlockData);
    }

    public SchematicBlueprintLoader(Path root, Logger logger) {
        this(null, root, logger, org.bukkit.Bukkit::createBlockData);
    }

    SchematicBlueprintLoader(Path root, Logger logger,
                             java.util.function.Function<String, org.bukkit.block.data.BlockData> blockData) {
        this(null, root, logger, blockData);
    }

    private SchematicBlueprintLoader(JavaPlugin plugin, Path root, Logger logger,
                                     java.util.function.Function<String, org.bukkit.block.data.BlockData> blockData) {
        this.plugin = plugin;
        this.root = root;
        this.logger = logger;
        this.blockData = blockData;
    }

    public BlueprintCatalog load() {
        Map<BlueprintType, BlueprintDefinition> definitions = new EnumMap<>(BlueprintType.class);
        List<BlueprintType> schematicTypes = List.of(BlueprintType.RATHAUS, BlueprintType.WOHNHAUS,
                BlueprintType.BAUHUETTE, BlueprintType.FARM, BlueprintType.FARM_II, BlueprintType.MINE,
                BlueprintType.MINE_II, BlueprintType.LAGERHAUS, BlueprintType.BIBLIOTHEK, BlueprintType.WOHNHAUS_II);
        for (BlueprintType type : schematicTypes) {
            try {
                saveDefaults(type);
                upgradeBundledDefault(type);
                BlueprintDefinition definition = loadDefinition(type);
                definitions.put(type, definition);
                logger.info("Schematic-Blaupause aktiviert: " + type + " · " + definition.blocks().size()
                        + " Blöcke · " + definition.metadata().version());
            } catch (Exception exception) {
                throw new IllegalStateException("Verbindliche Blaupause " + type + " konnte nicht geladen werden: "
                        + exception.getMessage(), exception);
            }
        }
        logger.info("Legacy-Bauplan ausdrücklich erhalten: SCHMIEDE (Schematic-Export steht noch aus)");
        return new BlueprintCatalog(definitions);
    }

    private BlueprintDefinition loadDefinition(BlueprintType type) throws Exception {
        Path directory = root.resolve(type.name().toLowerCase(Locale.ROOT));
        Path schematic = directory.resolve("main.schem");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(directory.resolve("blueprint.yml").toFile());
        List<Integer> size = vector(yaml, "size");
        List<Integer> anchor = vector(yaml, "anchor");
        List<Integer> rotationCenter = vector(yaml, "rotation-center");
        if (size.size() != 3 || size.stream().anyMatch(value -> value <= 0)) {
            throw new IllegalArgumentException("size muss drei positive Dimensionen enthalten");
        }
        if (anchor.size() != 3 || rotationCenter.size() != 3) {
            throw new IllegalArgumentException("anchor und rotation-center benötigen je drei Koordinaten");
        }
        if (!"layered".equals(yaml.getString("build_order"))) {
            throw new IllegalArgumentException("build_order muss 'layered' sein");
        }
        String version = yaml.getString("version");
        if (version == null || !version.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("version muss eine eindeutige Bauplanversion sein");
        }
        String entranceType = yaml.getString("entrance-type");
        if (!"door".equals(entranceType) && !"opening".equals(entranceType)) {
            throw new IllegalArgumentException("entrance-type muss door oder opening sein");
        }
        Map<ResourceType, Integer> costs = new HashMap<>();
        var costSection = yaml.getConfigurationSection("costs");
        if (costSection == null) throw new IllegalArgumentException("costs fehlt");
        for (String key : costSection.getKeys(false)) costs.put(ResourceType.valueOf(key), costSection.getInt(key));
        if (!type.cost().equals(costs)) throw new IllegalArgumentException("Kosten weichen von BlueprintType.cost() ab");

        ClipboardFormat format = ClipboardFormats.findByFile(schematic.toFile());
        if (format == null) throw new IllegalArgumentException("Unbekanntes Schematic-Format");
        List<OffsetBlock> blocks = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        try (InputStream input = Files.newInputStream(schematic);
             var reader = format.getReader(input);
             Clipboard clipboard = reader.read()) {
            BlockVector3 dimensions = clipboard.getDimensions();
            if (!size.equals(List.of(dimensions.getX(), dimensions.getY(), dimensions.getZ()))) {
                throw new IllegalArgumentException("Schematic-Dimension weicht von blueprint.yml ab");
            }
            if (!clipboard.getEntities().isEmpty()) throw new IllegalArgumentException("Entities sind nicht erlaubt");
            var tileEntities = rawTileEntities(clipboard);
            if (!tileEntities.isEmpty()) {
                throw new IllegalArgumentException("Tile-Entity-/Inventardaten sind nicht erlaubt: "
                        + tileEntities.size() + " Einträge");
            }
            BlockVector3 minimum = clipboard.getRegion().getMinimumPoint();
            for (BlockVector3 position : clipboard.getRegion()) {
                String blockState = clipboard.getBlock(position).getAsString();
                var data = blockData.apply(blockState);
                if (data.getMaterial().isAir()) {
                    skipped.add(position.subtract(minimum) + "=" + blockState);
                    continue;
                }
                blocks.add(new OffsetBlock(position.getX() - minimum.getX(), position.getY() - minimum.getY(),
                        position.getZ() - minimum.getZ(), data));
            }
        }
        blocks.sort(Comparator.comparingInt(OffsetBlock::y).thenComparingInt(OffsetBlock::x).thenComparingInt(OffsetBlock::z));
        int expectedBlocks = yaml.getInt("expected-blocks", -1);
        if (expectedBlocks != blocks.size()) {
            throw new IllegalArgumentException("Blockzahl " + blocks.size() + " statt erwarteter " + expectedBlocks
                    + "; übersprungen=" + skipped);
        }

        Point entrancePoint = point(yaml, "entrance");
        inside(entrancePoint, size, "entrance");
        OffsetBlock entrance;
        if ("door".equals(entranceType)) {
            entrance = blockAt(entrancePoint, blocks);
            validateDoor(entrance, blocks);
        } else {
            boolean blocked = blocks.stream().anyMatch(block -> same(block, entrancePoint)
                    || block.x() == entrancePoint.x() && block.y() == entrancePoint.y() + 1
                    && block.z() == entrancePoint.z());
            if (blocked) throw new IllegalArgumentException("Offener Eingang ist durch Schematic-Blöcke belegt");
            entrance = new OffsetBlock(entrancePoint.x(), entrancePoint.y(), entrancePoint.z(), null);
        }
        Point chestPoint = point(yaml, "builder-chest");
        inside(chestPoint, size, "builder-chest");
        OffsetBlock builderChest = blocks.stream().filter(block -> same(block, chestPoint)).findFirst()
                .orElse(new OffsetBlock(chestPoint.x(), chestPoint.y(), chestPoint.z(), null));
        if (builderChest.data() != null) {
            if (!(builderChest.data() instanceof org.bukkit.block.data.type.Chest chest)) {
                throw new IllegalArgumentException("builder-chest muss frei oder eine echte Kiste sein");
            }
            if (chest.getType() != org.bukkit.block.data.type.Chest.Type.SINGLE) {
                var opposite = chest.getType() == org.bukkit.block.data.type.Chest.Type.LEFT
                        ? org.bukkit.block.data.type.Chest.Type.RIGHT : org.bukkit.block.data.type.Chest.Type.LEFT;
                long partners = blocks.stream().filter(candidate -> candidate.data() instanceof org.bukkit.block.data.type.Chest other
                        && other.getFacing() == chest.getFacing() && other.getType() == opposite
                        && Math.abs(candidate.x() - chestPoint.x()) + Math.abs(candidate.z() - chestPoint.z()) == 1
                        && candidate.y() == chestPoint.y()).count();
                if (partners != 1) throw new IllegalArgumentException("Doppelkiste hat keine eindeutige Gegenhälfte");
            }
        }
        OffsetBlock jobSite = yaml.contains("job-site") ? blockAt(point(yaml, "job-site"), blocks) : null;
        List<BlueprintMetadata.BedPair> beds = new ArrayList<>();
        for (Map<?, ?> entry : yaml.getMapList("beds")) {
            OffsetBlock head = blockAt(point(entry, "head"), blocks);
            OffsetBlock foot = blockAt(point(entry, "foot"), blocks);
            if (!(head.data() instanceof Bed headBed) || headBed.getPart() != Bed.Part.HEAD
                    || !(foot.data() instanceof Bed footBed) || footBed.getPart() != Bed.Part.FOOT) {
                throw new IllegalArgumentException("Ungültiges Bett-Kopf-/Fußpaar");
            }
            if (head.y() != foot.y() || Math.abs(head.x() - foot.x()) + Math.abs(head.z() - foot.z()) != 1
                    || headBed.getFacing() != footBed.getFacing()) {
                throw new IllegalArgumentException("Bettpositionen oder -ausrichtung ist ungültig");
            }
            beds.add(new BlueprintMetadata.BedPair(head, foot));
        }
        inside(anchor, size, "anchor");
        inside(rotationCenter, size, "rotation-center");

        String actualHash = sha256(schematic);
        YamlConfiguration source = YamlConfiguration.loadConfiguration(directory.resolve("source.yml").toFile());
        requireSource(source, "author");
        requireSource(source, "license");
        requireSource(source, "changes");
        requireSource(source, "import-date");
        String originalHash = source.getString("original-sha256");
        if (originalHash == null || !originalHash.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalArgumentException("source.yml: original-sha256 muss eine SHA256-Prüfsumme sein");
        }
        String contentHash = source.getString("content-sha256");
        if (!actualHash.equalsIgnoreCase(contentHash)) {
            throw new IllegalArgumentException("content-sha256 stimmt nicht mit main.schem überein");
        }
        BlueprintMetadata metadata = new BlueprintMetadata(size, anchor, rotationCenter, entrance, builderChest, jobSite,
                beds, costs, "layered", entranceType, version);
        return new BlueprintDefinition(type, metadata, blocks, actualHash);
    }

    private static java.util.Collection<com.sk89q.jnbt.CompoundTag> rawTileEntities(Clipboard clipboard) {
        Clipboard source = clipboard;
        if (source instanceof com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard blockArray) {
            source = blockArray.getParent();
        }
        if (source instanceof com.fastasyncworldedit.core.extent.clipboard.LinearClipboard linear) {
            return linear.getTileEntities();
        }
        if (source instanceof com.fastasyncworldedit.core.queue.IBlocks blocks) return blocks.getTiles().values();
        throw new IllegalArgumentException("Blockentitydaten können nicht geprüft werden: " + source.getClass().getName());
    }

    private void validateDoor(OffsetBlock entrance, List<OffsetBlock> blocks) {
        if (!(entrance.data() instanceof Door bottom) || bottom.getHalf() != Door.Half.BOTTOM) {
            throw new IllegalArgumentException("entrance muss eine untere Türhälfte sein");
        }
        OffsetBlock top = blockAt(new Point(entrance.x(), entrance.y() + 1, entrance.z()), blocks);
        if (!(top.data() instanceof Door upper) || upper.getHalf() != Door.Half.TOP
                || upper.getFacing() != bottom.getFacing() || upper.getHinge() != bottom.getHinge()) {
            throw new IllegalArgumentException("Obere Türhälfte fehlt oder passt nicht");
        }
    }

    private void saveDefaults(BlueprintType type) throws Exception {
        String directory = type.name().toLowerCase(Locale.ROOT);
        for (String file : List.of("main.schem", "blueprint.yml", "source.yml")) {
            Path target = root.resolve(directory).resolve(file);
            if (Files.exists(target)) continue;
            Files.createDirectories(target.getParent());
            String resource = "blueprints/" + directory + "/" + file;
            if (plugin != null) {
                plugin.saveResource(resource, false);
            } else {
                try (InputStream input = SchematicBlueprintLoader.class.getResourceAsStream("/" + resource)) {
                    if (input == null) throw new IllegalArgumentException("Ressource fehlt: " + resource);
                    Files.copy(input, target);
                }
            }
        }
    }

    private void upgradeBundledDefault(BlueprintType type) throws Exception {
        if (type != BlueprintType.RATHAUS && type != BlueprintType.WOHNHAUS) return;
        java.util.Set<String> previousHashes = type == BlueprintType.RATHAUS
                ? java.util.Set.of("ce06d81ad4c262f919c612576bc41b8860be19bd9c4cfbd628358c956af4a673")
                : java.util.Set.of("100b2c2d764707ba112ad318c570aced1b7c1a02a052cd5d8c203259b60582eb",
                        "6e72dd9677ac8f2a32b46e1d66097ea8da6973adb9c51c3c687475defdbda9f9");
        String directoryName = type.name().toLowerCase(Locale.ROOT);
        Path directory = root.resolve(directoryName);
        Path schematic = directory.resolve("main.schem");
        if (!previousHashes.contains(sha256(schematic))) return;
        YamlConfiguration source = YamlConfiguration.loadConfiguration(directory.resolve("source.yml").toFile());
        if (!previousHashes.contains(source.getString("content-sha256"))) return;
        Map<String, Object> expectedYaml = leafValues(legacyPilotYaml(type));
        Map<String, Object> actualYaml = leafValues(YamlConfiguration.loadConfiguration(
                directory.resolve("blueprint.yml").toFile()));
        if (!expectedYaml.equals(actualYaml)) return;

        List<String> filenames = List.of("main.schem", "blueprint.yml", "source.yml");
        List<Path> staged = new ArrayList<>();
        try {
            for (String filename : filenames) {
                Path temporary = Files.createTempFile(directory, filename + "-", ".upgrading");
                staged.add(temporary);
                copyResource("blueprints/" + directoryName + "/" + filename, temporary);
            }
            for (String filename : filenames) {
                backup(directory.resolve(filename), directory.resolve(filename + ".v037-alpha1.bak"));
            }
            for (int index = 0; index < filenames.size(); index++) {
                Files.move(staged.get(index), directory.resolve(filenames.get(index)),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            logger.info("Standard-Schematic " + type + " auf Alexanders Modell aktualisiert; 0.3.7-Dateien gesichert.");
        } catch (Exception exception) {
            for (String filename : filenames) {
                Path backup = directory.resolve(filename + ".v037-alpha1.bak");
                if (Files.exists(backup)) Files.copy(backup, directory.resolve(filename),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            throw exception;
        } finally {
            for (Path temporary : staged) Files.deleteIfExists(temporary);
        }
    }

    private static YamlConfiguration legacyPilotYaml(BlueprintType type) {
        YamlConfiguration expected = new YamlConfiguration();
        expected.set("name", type.displayName());
        expected.set("size", List.of(5, 5, 5));
        expected.set("anchor", List.of(0, 0, 0));
        expected.set("rotation-center", List.of(0, 0, 0));
        expected.set("entrance", List.of(2, 1, 0));
        expected.set("builder-chest", List.of(2, 1, 3));
        if (type == BlueprintType.RATHAUS) expected.set("job-site", List.of(2, 1, 2));
        expected.set("beds", type == BlueprintType.WOHNHAUS ? List.of(
                Map.of("head", List.of(1, 1, 1), "foot", List.of(1, 1, 2)),
                Map.of("head", List.of(2, 1, 1), "foot", List.of(2, 1, 2))) : List.of());
        expected.set("build_order", "layered");
        expected.set("expected-blocks", type == BlueprintType.RATHAUS ? 99 : 102);
        expected.set("costs.HOLZ", 32);
        expected.set("costs.STEIN", 16);
        return expected;
    }

    private boolean sameYaml(Path actual, String resource) throws Exception {
        YamlConfiguration expected = new YamlConfiguration();
        try (InputStream input = resource(resource);
                java.io.InputStreamReader reader = new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8)) {
            expected.load(reader);
        }
        return leafValues(expected).equals(leafValues(YamlConfiguration.loadConfiguration(actual.toFile())));
    }

    private static Map<String, Object> leafValues(YamlConfiguration yaml) {
        Map<String, Object> values = new HashMap<>();
        yaml.getValues(true).forEach((key, value) -> {
            if (!(value instanceof org.bukkit.configuration.ConfigurationSection)) values.put(key, value);
        });
        return values;
    }

    private InputStream resource(String resource) {
        InputStream input = plugin != null ? plugin.getResource(resource)
                : SchematicBlueprintLoader.class.getResourceAsStream("/" + resource);
        if (input == null) throw new IllegalArgumentException("Ressource fehlt: " + resource);
        return input;
    }

    private void copyResource(String resource, Path target) throws Exception {
        try (InputStream input = resource(resource)) {
            Files.copy(input, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void backup(Path source, Path backup) throws Exception {
        if (!Files.exists(backup)) Files.copy(source, backup);
    }

    private static String describeLegacyDifferences(BlueprintType type, List<OffsetBlock> loaded) {
        Map<String, String> expected = byPosition(BlueprintBlocks.blocks(type));
        Map<String, String> actual = byPosition(loaded);
        Map<String, String> missing = new HashMap<>(expected);
        missing.keySet().removeAll(actual.keySet());
        Map<String, String> unexpected = new HashMap<>(actual);
        unexpected.keySet().removeAll(expected.keySet());
        Map<String, String> different = new HashMap<>();
        expected.forEach((position, data) -> {
            if (actual.containsKey(position) && !data.equals(actual.get(position))) {
                different.put(position, data + " != " + actual.get(position));
            }
        });
        return "Legacy fehlend=" + missing + ", unerwartet=" + unexpected + ", abweichend=" + different;
    }

    private static Map<String, String> byPosition(List<OffsetBlock> blocks) {
        Map<String, String> result = new HashMap<>();
        for (OffsetBlock block : blocks) {
            result.put(block.x() + "/" + block.y() + "/" + block.z(), block.data().getAsString());
        }
        return result;
    }

    private static OffsetBlock blockAt(Point point, List<OffsetBlock> blocks) {
        return blocks.stream().filter(block -> same(block, point)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Kein Schematic-Block an Position " + point));
    }

    private static boolean same(OffsetBlock block, Point point) {
        return block.x() == point.x() && block.y() == point.y() && block.z() == point.z();
    }

    private static boolean same(OffsetBlock block, List<Integer> point) {
        return block.x() == point.get(0) && block.y() == point.get(1) && block.z() == point.get(2);
    }

    private static void inside(List<Integer> point, List<Integer> size, String name) {
        for (int index = 0; index < 3; index++) {
            if (point.get(index) < 0 || point.get(index) >= size.get(index)) {
                throw new IllegalArgumentException(name + " liegt außerhalb des Schematics: " + point);
            }
        }
    }

    private static void inside(Point point, List<Integer> size, String name) {
        inside(List.of(point.x(), point.y(), point.z()), size, name);
    }

    private static List<Integer> vector(YamlConfiguration yaml, String path) {
        return List.copyOf(yaml.getIntegerList(path));
    }

    private static Point point(YamlConfiguration yaml, String path) {
        List<Integer> values = vector(yaml, path);
        if (values.size() != 3) throw new IllegalArgumentException(path + " benötigt drei Koordinaten");
        return new Point(values.get(0), values.get(1), values.get(2));
    }

    private static Point point(Map<?, ?> map, String key) {
        Object raw = map.get(key);
        if (!(raw instanceof List<?> values) || values.size() != 3) {
            throw new IllegalArgumentException(key + " benötigt drei Koordinaten");
        }
        return new Point(number(values.get(0)), number(values.get(1)), number(values.get(2)));
    }

    private static int number(Object value) {
        if (!(value instanceof Number number)) throw new IllegalArgumentException("Koordinate ist keine Zahl: " + value);
        return number.intValue();
    }

    private static void requireSource(YamlConfiguration source, String key) {
        String value = source.getString(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("source.yml: " + key + " fehlt");
    }

    private static String sha256(Path file) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file));
        StringBuilder result = new StringBuilder(digest.length * 2);
        for (byte value : digest) result.append(String.format("%02x", value));
        return result.toString();
    }

    private record Point(int x, int y, int z) {
    }
}
