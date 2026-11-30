package eu.praxios.blocklords.service;

import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.extension.platform.AbstractPlatform;
import com.sk89q.worldedit.world.registry.BundledRegistries;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.OffsetBlock;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class SchematicBlueprintLoaderTest {
    @TempDir Path temp;
    private BlueprintCatalog catalog;
    private com.sk89q.worldedit.extension.platform.Platform platform;
    private Logger logger;
    private java.util.logging.Handler logHandler;
    private final java.util.List<String> warnings = new java.util.ArrayList<>();

    @BeforeEach
    void setup() {
        MockBukkit.mock();
        platform = new TestPlatform();
        WorldEdit.getInstance().getPlatformManager().register(platform);
        WorldEdit.getInstance().getPlatformManager().handlePlatformsRegistered(
                new com.sk89q.worldedit.event.platform.PlatformsRegisteredEvent());
        logger = Logger.getLogger("test-" + System.nanoTime());
        logger.setUseParentHandlers(false);
        logHandler = new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord record) {
                if (record.getLevel().intValue() >= java.util.logging.Level.WARNING.intValue()) {
                    warnings.add(record.getMessage());
                }
            }
            @Override public void flush() { }
            @Override public void close() { }
        };
        logger.addHandler(logHandler);
        catalog = new SchematicBlueprintLoader(Path.of("src/main/resources/blueprints"), logger).load();
    }

    @AfterEach
    void close() {
        if (logger != null) logger.removeHandler(logHandler);
        if (platform != null) WorldEdit.getInstance().getPlatformManager().unregister(platform);
        MockBukkit.unmock();
    }

    @Test
    void realPilotSchematicsMatchLegacyBlockDataAndMetadata() {
        assertTrue(catalog.metadata(BlueprintType.RATHAUS).isPresent(), warnings::toString);
        assertTrue(catalog.metadata(BlueprintType.WOHNHAUS).isPresent(), warnings::toString);
        assertSameBlueprint(BlueprintType.RATHAUS, 99);
        assertSameBlueprint(BlueprintType.WOHNHAUS, 102);
        assertEquals(2, catalog.metadata(BlueprintType.WOHNHAUS).orElseThrow().beds().size());
        assertEquals("layered", catalog.metadata(BlueprintType.RATHAUS).orElseThrow().buildOrder());
    }

    @Test
    void invalidContentHashFallsBackOnlyForThatBlueprint() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration source = YamlConfiguration.loadConfiguration(root.resolve("rathaus/source.yml").toFile());
        source.set("content-sha256", "0".repeat(64));
        source.save(root.resolve("rathaus/source.yml").toFile());

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.RATHAUS).isEmpty());
        assertSameBlueprint(BlueprintType.RATHAUS, 99, loaded);
        assertTrue(loaded.metadata(BlueprintType.WOHNHAUS).isPresent());
    }

    @Test
    void invalidCostsFallBackToLegacy() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("rathaus/blueprint.yml").toFile());
        yaml.set("costs.STEIN", 15);
        yaml.save(root.resolve("rathaus/blueprint.yml").toFile());

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.RATHAUS).isEmpty());
        assertSameBlueprint(BlueprintType.RATHAUS, 99, loaded);
    }

    @Test
    void invalidDimensionFallsBackToLegacy() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("rathaus/blueprint.yml").toFile());
        yaml.set("size", java.util.List.of(4, 5, 5));
        yaml.save(root.resolve("rathaus/blueprint.yml").toFile());

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.RATHAUS).isEmpty());
        assertSameBlueprint(BlueprintType.RATHAUS, 99, loaded);
    }

    @Test
    void invalidDoorFallsBackToLegacy() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("rathaus/blueprint.yml").toFile());
        yaml.set("entrance", java.util.List.of(0, 0, 0));
        yaml.save(root.resolve("rathaus/blueprint.yml").toFile());

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.RATHAUS).isEmpty());
        assertSameBlueprint(BlueprintType.RATHAUS, 99, loaded);
    }

    @Test
    void invalidBedFallsBackToLegacy() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("wohnhaus/blueprint.yml").toFile());
        yaml.set("beds", java.util.List.of(java.util.Map.of(
                "head", java.util.List.of(0, 0, 0), "foot", java.util.List.of(1, 1, 2))));
        yaml.save(root.resolve("wohnhaus/blueprint.yml").toFile());

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.WOHNHAUS).isEmpty());
        assertSameBlueprint(BlueprintType.WOHNHAUS, 102, loaded);
    }

    @Test
    void bundledWohnhausUpgradePreservesOriginalAsBackup() throws Exception {
        Path root = copyDefaults();
        installAlpha1Wohnhaus(root);

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.WOHNHAUS).isPresent(), warnings::toString);
        assertSameBlueprint(BlueprintType.WOHNHAUS, 102, loaded);
        assertArrayEquals(Files.readAllBytes(Path.of("src/main/resources/blueprints/wohnhaus/main.schem")),
                Files.readAllBytes(root.resolve("wohnhaus/main.schem")));
        assertArrayEquals(Files.readAllBytes(Path.of("src/test/resources/fixtures/wohnhaus-alpha1.schem")),
                Files.readAllBytes(root.resolve("wohnhaus/main.schem.v031-alpha1.bak")));
    }

    @Test
    void changedWohnhausConfigurationIsNotMigrated() throws Exception {
        Path root = copyDefaults();
        installAlpha1Wohnhaus(root);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("wohnhaus/blueprint.yml").toFile());
        yaml.set("costs.STEIN", 17);
        yaml.save(root.resolve("wohnhaus/blueprint.yml").toFile());

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.WOHNHAUS).isEmpty());
        assertSameBlueprint(BlueprintType.WOHNHAUS, 102, loaded);
        assertArrayEquals(Files.readAllBytes(Path.of("src/test/resources/fixtures/wohnhaus-alpha1.schem")),
                Files.readAllBytes(root.resolve("wohnhaus/main.schem")));
        assertFalse(Files.exists(root.resolve("wohnhaus/main.schem.v031-alpha1.bak")));
    }

    @Test
    void missingDefaultFileIsRestored() throws Exception {
        Path root = copyDefaults();
        Files.delete(root.resolve("rathaus/main.schem"));

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(Files.exists(root.resolve("rathaus/main.schem")));
        assertSameBlueprint(BlueprintType.RATHAUS, 99, loaded);
    }

    @Test
    void tileEntityDataFallsBackWithClearReason() throws Exception {
        Path root = copyDefaults();
        rewriteSchematic(root.resolve("rathaus/main.schem"), clipboard -> {
            com.sk89q.worldedit.math.BlockVector3 position = com.sk89q.worldedit.math.BlockVector3.at(2, 1, 2);
            com.sk89q.jnbt.CompoundTag book = new com.sk89q.jnbt.CompoundTag(Map.of(
                    "id", new com.sk89q.jnbt.StringTag("minecraft:written_book")));
            com.sk89q.jnbt.CompoundTag nbt = new com.sk89q.jnbt.CompoundTag(Map.of(
                    "id", new com.sk89q.jnbt.StringTag("minecraft:lectern"), "Book", book));
            clipboard.setBlock(position, new com.sk89q.worldedit.world.block.BaseBlock(clipboard.getBlock(position), nbt));
        });
        warnings.clear();

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.RATHAUS).isEmpty());
        assertTrue(loaded.metadata(BlueprintType.WOHNHAUS).isPresent());
        assertSameBlueprint(BlueprintType.RATHAUS, 99, loaded);
        assertTrue(warnings.stream().anyMatch(message -> message.contains("RATHAUS")
                && message.contains("Tile-Entity-/Inventardaten")), warnings::toString);
    }

    @Test
    void entityFallsBackWithClearReason() throws Exception {
        Path root = copyDefaults();
        rewriteSchematic(root.resolve("rathaus/main.schem"), clipboard -> {
            com.sk89q.jnbt.CompoundTag nbt = new com.sk89q.jnbt.CompoundTag(Map.of(
                    "id", new com.sk89q.jnbt.StringTag("minecraft:zombie")));
            com.sk89q.worldedit.world.entity.EntityType type =
                    new com.sk89q.worldedit.world.entity.EntityType("minecraft:zombie");
            com.sk89q.worldedit.world.entity.EntityType.REGISTRY.register(type.id(), type);
            com.sk89q.worldedit.entity.BaseEntity entity = new com.sk89q.worldedit.entity.BaseEntity(type, nbt);
            clipboard.createEntity(new com.sk89q.worldedit.util.Location(clipboard, 1.5, 1.0, 1.5), entity);
            assertFalse(clipboard.getEntities().isEmpty(), "Entity-Fixture fehlt im Clipboard");
        });
        Path schematic = root.resolve("rathaus/main.schem");
        com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat format =
                com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats.findByFile(schematic.toFile());
        try (java.io.InputStream input = Files.newInputStream(schematic);
                var reader = format.getReader(input);
                com.sk89q.worldedit.extent.clipboard.Clipboard clipboard = reader.read()) {
            assertFalse(clipboard.getEntities().isEmpty(), "Entity fehlt nach dem Lesen der Fixture-Datei");
        }
        warnings.clear();

        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger).load();

        assertTrue(loaded.metadata(BlueprintType.RATHAUS).isEmpty());
        assertTrue(loaded.metadata(BlueprintType.WOHNHAUS).isPresent());
        assertSameBlueprint(BlueprintType.RATHAUS, 99, loaded);
        assertTrue(warnings.stream().anyMatch(message -> message.contains("RATHAUS")
                && message.contains("Entities sind nicht erlaubt")), warnings::toString);
    }

    @Test
    void rotationsAndNegativeChunkFootprintsUseTheLoadedBlueprints() {
        java.util.UUID world = java.util.UUID.fromString("630b6416-1821-449b-b491-3c2338f02886");
        int[][] entrancePositions = {{2, 0}, {0, 2}, {-2, 0}, {0, -2}};
        for (BlueprintType type : java.util.List.of(BlueprintType.RATHAUS, BlueprintType.WOHNHAUS)) {
            for (int step = 0; step < 4; step++) {
                int rotation = step * 90;
                eu.praxios.blocklords.model.BuildLocation location =
                        new eu.praxios.blocklords.model.BuildLocation(world, -17, 96, -17, rotation);
                java.util.Set<eu.praxios.blocklords.model.ChunkKey> expected = new java.util.HashSet<>();
                for (OffsetBlock block : catalog.blocks(type)) {
                    int[] rotated = ChunkGeometry.rotate(block.x(), block.z(), rotation);
                    expected.add(eu.praxios.blocklords.model.ChunkKey.of(
                            world, location.x() + rotated[0], location.z() + rotated[1]));
                }
                java.util.Set<eu.praxios.blocklords.model.ChunkKey> actual = new java.util.HashSet<>();
                for (int x = -3; x <= 0; x++) {
                    for (int z = -3; z <= 0; z++) {
                        eu.praxios.blocklords.model.ChunkKey chunk =
                                new eu.praxios.blocklords.model.ChunkKey(world, x, z);
                        if (ChunkGeometry.intersects(chunk, type, location, catalog)) actual.add(chunk);
                    }
                }
                assertEquals(expected, actual, type + " @ " + rotation);
                assertEquals(new int[]{4, 2, 1, 2}[step], expected.size(), type + " Chunks @ " + rotation);
                assertTrue(expected.stream().allMatch(chunk -> chunk.chunkX() < 0 && chunk.chunkZ() < 0));
                OffsetBlock entrance = catalog.entrance(type);
                int[] rotated = ChunkGeometry.rotate(entrance.x(), entrance.z(), rotation);
                assertArrayEquals(entrancePositions[step], rotated, type + " Eingang @ " + rotation);
            }
        }
    }

    private void assertSameBlueprint(BlueprintType type, int expectedSize) {
        assertSameBlueprint(type, expectedSize, catalog);
    }

    private void assertSameBlueprint(BlueprintType type, int expectedSize, BlueprintCatalog loaded) {
        assertEquals(expectedSize, loaded.blocks(type).size());
        Map<String, String> expected = byPosition(BlueprintBlocks.blocks(type));
        Map<String, String> actual = byPosition(loaded.blocks(type));
        assertEquals(expected, actual, () -> {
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
            return type + ": fehlend=" + missing + ", unerwartet=" + unexpected + ", abweichend=" + different
                    + ", erwartet=" + expected.size() + ", tatsächlich=" + actual.size();
        });
        loaded.metadata(type).ifPresent(metadata -> assertEquals(type.cost(), metadata.costs()));
    }

    private Map<String, String> byPosition(java.util.List<OffsetBlock> blocks) {
        Map<String, String> result = new HashMap<>();
        for (OffsetBlock block : blocks) {
            result.put(block.x() + "/" + block.y() + "/" + block.z(), block.data().getAsString());
        }
        return result;
    }

    private static final class TestPlatform extends AbstractPlatform {
        @Override public com.sk89q.worldedit.world.registry.Registries getRegistries() {
            return new com.sk89q.worldedit.world.registry.Registries() {
                private final BundledRegistries bundled = BundledRegistries.getInstance();
                private final Map<String, java.util.List<com.sk89q.worldedit.registry.state.Property<?>>> properties =
                        Map.of(
                                "minecraft:oak_door", java.util.List.of(
                                        new com.sk89q.worldedit.registry.state.EnumProperty("facing",
                                                java.util.Arrays.asList("north", "east", "south", "west")),
                                        new com.sk89q.worldedit.registry.state.EnumProperty("half",
                                                java.util.Arrays.asList("upper", "lower")),
                                        new com.sk89q.worldedit.registry.state.EnumProperty("hinge",
                                                java.util.Arrays.asList("left", "right")),
                                        new com.sk89q.worldedit.registry.state.BooleanProperty("open",
                                                java.util.Arrays.asList(true, false)),
                                        new com.sk89q.worldedit.registry.state.BooleanProperty("powered",
                                                java.util.Arrays.asList(true, false))),
                                "minecraft:red_bed", java.util.List.of(
                                        new com.sk89q.worldedit.registry.state.EnumProperty("facing",
                                                java.util.Arrays.asList("north", "east", "south", "west")),
                                        new com.sk89q.worldedit.registry.state.BooleanProperty("occupied",
                                                java.util.Arrays.asList(true, false)),
                                        new com.sk89q.worldedit.registry.state.EnumProperty("part",
                                                java.util.Arrays.asList("head", "foot"))),
                                "minecraft:lectern", java.util.List.of(
                                        new com.sk89q.worldedit.registry.state.EnumProperty("facing",
                                                java.util.Arrays.asList("north", "east", "south", "west")),
                                        new com.sk89q.worldedit.registry.state.BooleanProperty("has_book",
                                                java.util.Arrays.asList(true, false)),
                                        new com.sk89q.worldedit.registry.state.BooleanProperty("powered",
                                                java.util.Arrays.asList(true, false))));
                private final com.sk89q.worldedit.world.registry.BundledBlockRegistry blocks =
                        new com.sk89q.worldedit.world.registry.BundledBlockRegistry() {
                    @Override public java.util.Collection<String> values() {
                        return java.util.List.of(
                                "minecraft:unused",
                                "minecraft:air",
                                "minecraft:cave_air",
                                "minecraft:void_air",
                                "minecraft:cobblestone",
                                "minecraft:oak_planks",
                                "minecraft:oak_door[facing=north,half=lower,hinge=left,open=false,powered=false]",
                                "minecraft:red_bed[facing=north,occupied=false,part=foot]",
                                "minecraft:lectern[facing=north,has_book=false,powered=false]");
                    }
                    @Override public Map<String, com.sk89q.worldedit.registry.state.Property<?>> getProperties(
                            com.sk89q.worldedit.world.block.BlockType type) {
                        return properties.getOrDefault(type.id(), java.util.List.of()).stream()
                                .collect(java.util.stream.Collectors.toMap(
                                        com.sk89q.worldedit.registry.state.Property::getName, property -> property));
                    }
                    @Override public Map<String, java.util.List<com.sk89q.worldedit.registry.state.Property<?>>>
                    getAllProperties() {
                        return properties;
                    }
                };
                @Override public com.sk89q.worldedit.world.registry.BlockRegistry getBlockRegistry() { return blocks; }
                @Override public com.sk89q.worldedit.world.registry.ItemRegistry getItemRegistry() {
                    return bundled.getItemRegistry();
                }
                @Override public com.sk89q.worldedit.world.registry.EntityRegistry getEntityRegistry() {
                    return bundled.getEntityRegistry();
                }
                @Override public com.sk89q.worldedit.world.registry.BiomeRegistry getBiomeRegistry() {
                    return bundled.getBiomeRegistry();
                }
                @Override public com.sk89q.worldedit.world.registry.BlockCategoryRegistry getBlockCategoryRegistry() {
                    return bundled.getBlockCategoryRegistry();
                }
                @Override public com.sk89q.worldedit.world.registry.ItemCategoryRegistry getItemCategoryRegistry() {
                    return bundled.getItemCategoryRegistry();
                }
            };
        }
        @Override public int getDataVersion() { return 0; }
        @Override public boolean isValidMobType(String type) { return true; }
        @Override public void reload() { }
        @Override public com.sk89q.worldedit.entity.Player matchPlayer(com.sk89q.worldedit.entity.Player player) {
            return null;
        }
        @Override public com.sk89q.worldedit.world.World matchWorld(com.sk89q.worldedit.world.World world) {
            return null;
        }
        @Override public void registerCommands(org.enginehub.piston.CommandManager manager) { }
        @Override public void setGameHooksEnabled(boolean enabled) { }
        @Override public com.sk89q.worldedit.LocalConfiguration getConfiguration() { return new TestConfiguration(); }
        @Override public String getVersion() { return "test"; }
        @Override public String getPlatformName() { return "test"; }
        @Override public String getPlatformVersion() { return "test"; }
        @Override public java.util.Map<com.sk89q.worldedit.extension.platform.Capability,
                com.sk89q.worldedit.extension.platform.Preference> getCapabilities() {
            return Map.of(
                    com.sk89q.worldedit.extension.platform.Capability.WORLD_EDITING,
                    com.sk89q.worldedit.extension.platform.Preference.NORMAL,
                    com.sk89q.worldedit.extension.platform.Capability.CONFIGURATION,
                    com.sk89q.worldedit.extension.platform.Preference.NORMAL,
                    com.sk89q.worldedit.extension.platform.Capability.USER_COMMANDS,
                    com.sk89q.worldedit.extension.platform.Preference.NORMAL,
                    com.sk89q.worldedit.extension.platform.Capability.PERMISSIONS,
                    com.sk89q.worldedit.extension.platform.Preference.NORMAL,
                    com.sk89q.worldedit.extension.platform.Capability.GAME_HOOKS,
                    com.sk89q.worldedit.extension.platform.Preference.NORMAL,
                    com.sk89q.worldedit.extension.platform.Capability.WORLDEDIT_CUI,
                    com.sk89q.worldedit.extension.platform.Preference.NORMAL);
        }
        @Override public java.util.Set<com.sk89q.worldedit.util.SideEffect> getSupportedSideEffects() { return Set.of(); }
        @Override public com.fastasyncworldedit.core.extent.processor.lighting.RelighterFactory getRelighterFactory() {
            return null;
        }
        @Override public int versionMinY() { return -64; }
        @Override public int versionMaxY() { return 320; }
    }

    private static final class TestConfiguration extends com.sk89q.worldedit.LocalConfiguration {
        @Override public void load() { }
    }

    private void installAlpha1Wohnhaus(Path root) throws Exception {
        Path main = root.resolve("wohnhaus/main.schem");
        Files.copy(Path.of("src/test/resources/fixtures/wohnhaus-alpha1.schem"), main,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        YamlConfiguration source = YamlConfiguration.loadConfiguration(root.resolve("wohnhaus/source.yml").toFile());
        source.set("content-sha256", "6e72dd9677ac8f2a32b46e1d66097ea8da6973adb9c51c3c687475defdbda9f9");
        source.save(root.resolve("wohnhaus/source.yml").toFile());
    }

    private void rewriteSchematic(Path path,
            java.util.function.Consumer<com.sk89q.worldedit.extent.clipboard.Clipboard> changes) throws Exception {
        com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat format =
                com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats.findByFile(path.toFile());
        assertNotNull(format);
        try (java.io.InputStream input = Files.newInputStream(path);
                var reader = format.getReader(input);
                com.sk89q.worldedit.extent.clipboard.Clipboard source = reader.read();
                com.sk89q.worldedit.extent.clipboard.Clipboard modified =
                        new com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard(source.getRegion())) {
            modified.setOrigin(source.getOrigin());
            for (com.sk89q.worldedit.math.BlockVector3 position : source.getRegion()) {
                modified.setBlock(position, source.getBlock(position));
            }
            changes.accept(modified);
            try (java.io.OutputStream output = Files.newOutputStream(path);
                    var writer = format.getWriter(output)) {
                writer.write(modified);
            }
        }
        YamlConfiguration source = YamlConfiguration.loadConfiguration(path.resolveSibling("source.yml").toFile());
        String hash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(path)));
        source.set("content-sha256", hash);
        source.save(path.resolveSibling("source.yml").toFile());
    }

    private Path copyDefaults() throws IOException {
        Path source = Path.of("src/main/resources/blueprints");
        try (var paths = Files.walk(source)) {
            for (Path path : paths.toList()) {
                if (Files.isDirectory(path)) continue;
                Path target = temp.resolve(source.relativize(path).toString());
                Files.createDirectories(target.getParent());
                Files.copy(path, target);
            }
        }
        return temp;
    }
}
