package eu.praxios.blocklords.service;

import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.extension.platform.AbstractPlatform;
import com.sk89q.worldedit.world.registry.BundledRegistries;
import eu.praxios.blocklords.model.BlueprintMetadata;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.OffsetBlock;
import org.bukkit.Material;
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
        catalog = new SchematicBlueprintLoader(Path.of("src/main/resources/blueprints"), logger, SchematicTestRegistries::createBlockData).load();
    }

    @AfterEach
    void close() {
        if (logger != null) logger.removeHandler(logHandler);
        if (platform != null) WorldEdit.getInstance().getPlatformManager().unregister(platform);
        MockBukkit.unmock();
    }

    @Test
    void realSchematicsMatchOriginalBlockCountsAndMetadata() {
        Map<BlueprintType, Integer> expected = Map.of(
                BlueprintType.RATHAUS, 485, BlueprintType.WOHNHAUS, 244, BlueprintType.BAUHUETTE, 258,
                BlueprintType.FARM, 288, BlueprintType.FARM_II, 498, BlueprintType.MINE, 220,
                BlueprintType.MINE_II, 280, BlueprintType.LAGERHAUS, 295, BlueprintType.BIBLIOTHEK, 455,
                BlueprintType.WOHNHAUS_II, 392);
        expected.forEach((type, blocks) -> {
            assertTrue(catalog.metadata(type).isPresent(), () -> type + ": " + warnings);
            assertEquals(blocks, catalog.blocks(type).size(), type::name);
            assertEquals("alexander-2026-12-02-v1", catalog.version(type));
            assertEquals(type.cost(), catalog.metadata(type).orElseThrow().costs());
        });
        assertEquals(2, catalog.metadata(BlueprintType.WOHNHAUS).orElseThrow().beds().size());
        assertEquals(4, catalog.metadata(BlueprintType.WOHNHAUS_II).orElseThrow().beds().size());
        assertEquals(2, catalog.metadata(BlueprintType.BAUHUETTE).orElseThrow().beds().size());
        assertEquals(2, catalog.metadata(BlueprintType.FARM).orElseThrow().beds().size());
        assertEquals(4, catalog.metadata(BlueprintType.FARM_II).orElseThrow().beds().size());
        assertEquals(2, catalog.metadata(BlueprintType.MINE).orElseThrow().beds().size());
        assertEquals(4, catalog.metadata(BlueprintType.MINE_II).orElseThrow().beds().size());
    }

    @Test
    void legacyAndCurrentVersionsRemainDistinct() {
        assertEquals(99, catalog.blocks(BlueprintType.RATHAUS, BlueprintMetadata.LEGACY_VERSION).size());
        assertEquals(102, catalog.blocks(BlueprintType.WOHNHAUS, BlueprintMetadata.LEGACY_VERSION).size());
        assertEquals(485, catalog.blocks(BlueprintType.RATHAUS, catalog.version(BlueprintType.RATHAUS)).size());
        assertThrows(IllegalArgumentException.class,
                () -> catalog.blocks(BlueprintType.RATHAUS, "unbekannt"));
        assertEquals(1, BlueprintBlocks.blocks(BlueprintType.FARM).stream()
                .filter(block -> block.data() instanceof org.bukkit.block.data.type.Bed bed
                        && bed.getPart() == org.bukkit.block.data.type.Bed.Part.FOOT).count());
        assertEquals(2, catalog.blocks(BlueprintType.FARM).stream()
                .filter(block -> block.data() instanceof org.bukkit.block.data.type.Bed bed
                        && bed.getPart() == org.bukkit.block.data.type.Bed.Part.FOOT).count());
    }

    @Test
    void openEntrancesAndReservedChestsUseRealMetadata() {
        assertEquals("opening", catalog.metadata(BlueprintType.RATHAUS).orElseThrow().entranceType());
        assertEquals("opening", catalog.metadata(BlueprintType.LAGERHAUS).orElseThrow().entranceType());
        assertNull(catalog.entrance(BlueprintType.RATHAUS).data());
        assertInstanceOf(org.bukkit.block.data.type.Chest.class,
                catalog.builderChest(BlueprintType.RATHAUS).data());
        assertInstanceOf(org.bukkit.block.data.type.Chest.class,
                catalog.builderChest(BlueprintType.LAGERHAUS).data());
        assertNull(catalog.builderChest(BlueprintType.MINE).data());
        assertEquals(new eu.praxios.blocklords.model.OffsetBlock(3, 0, 3,
                        catalog.jobSite(BlueprintType.BAUHUETTE, Material.CRAFTER).data()),
                catalog.jobSite(BlueprintType.BAUHUETTE, Material.CRAFTER));
    }

    @Test
    void invalidContentHashIsRejected() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration source = YamlConfiguration.loadConfiguration(root.resolve("rathaus/source.yml").toFile());
        source.set("content-sha256", "0".repeat(64));
        source.save(root.resolve("rathaus/source.yml").toFile());
        assertLoadRejects(root);
    }

    @Test
    void invalidCostsAreRejected() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("rathaus/blueprint.yml").toFile());
        yaml.set("costs.STEIN", 15);
        yaml.save(root.resolve("rathaus/blueprint.yml").toFile());
        assertLoadRejects(root);
    }

    @Test
    void invalidDimensionIsRejected() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("rathaus/blueprint.yml").toFile());
        yaml.set("size", java.util.List.of(4, 5, 5));
        yaml.save(root.resolve("rathaus/blueprint.yml").toFile());
        assertLoadRejects(root);
    }

    @Test
    void invalidDoorIsRejected() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("wohnhaus/blueprint.yml").toFile());
        yaml.set("entrance", java.util.List.of(0, 0, 0));
        yaml.save(root.resolve("wohnhaus/blueprint.yml").toFile());
        assertLoadRejects(root);
    }

    @Test
    void invalidBedIsRejected() throws Exception {
        Path root = copyDefaults();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("wohnhaus/blueprint.yml").toFile());
        yaml.set("beds", java.util.List.of(java.util.Map.of(
                "head", java.util.List.of(0, 0, 0), "foot", java.util.List.of(1, 1, 2))));
        yaml.save(root.resolve("wohnhaus/blueprint.yml").toFile());
        assertLoadRejects(root);
    }

    @Test
    void bundledWohnhausUpgradePreservesOriginalAsBackup() throws Exception {
        Path root = copyDefaults();
        installAlpha1Wohnhaus(root);
        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger, SchematicTestRegistries::createBlockData).load();
        assertEquals(244, loaded.blocks(BlueprintType.WOHNHAUS).size());
        assertArrayEquals(Files.readAllBytes(Path.of("src/main/resources/blueprints/wohnhaus/main.schem")),
                Files.readAllBytes(root.resolve("wohnhaus/main.schem")));
        assertArrayEquals(Files.readAllBytes(Path.of("src/test/resources/fixtures/wohnhaus-alpha1.schem")),
                Files.readAllBytes(root.resolve("wohnhaus/main.schem.v037-alpha1.bak")));
        assertTrue(Files.exists(root.resolve("wohnhaus/source.yml.v037-alpha1.bak")));
        assertTrue(Files.exists(root.resolve("wohnhaus/blueprint.yml.v037-alpha1.bak")));
    }

    @Test
    void changedWohnhausConfigurationIsNotMigrated() throws Exception {
        Path root = copyDefaults();
        installAlpha1Wohnhaus(root);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(root.resolve("wohnhaus/blueprint.yml").toFile());
        yaml.set("costs.STEIN", 17);
        yaml.save(root.resolve("wohnhaus/blueprint.yml").toFile());
        assertLoadRejects(root);
        assertArrayEquals(Files.readAllBytes(Path.of("src/test/resources/fixtures/wohnhaus-alpha1.schem")),
                Files.readAllBytes(root.resolve("wohnhaus/main.schem")));
        assertFalse(Files.exists(root.resolve("wohnhaus/main.schem.v037-alpha1.bak")));
    }

    @Test
    void missingDefaultFileIsRestored() throws Exception {
        Path root = copyDefaults();
        Files.delete(root.resolve("rathaus/main.schem"));
        BlueprintCatalog loaded = new SchematicBlueprintLoader(root, logger, SchematicTestRegistries::createBlockData).load();
        assertTrue(Files.exists(root.resolve("rathaus/main.schem")));
        assertEquals(485, loaded.blocks(BlueprintType.RATHAUS).size());
    }

    @Test
    void tileEntityDataIsRejected() throws Exception {
        Path root = copyDefaults();
        rewriteSchematic(root.resolve("rathaus/main.schem"), clipboard -> {
            var position = clipboard.getRegion().getMinimumPoint().add(11, 1, 6);
            com.sk89q.jnbt.CompoundTag nbt = new com.sk89q.jnbt.CompoundTag(Map.of(
                    "id", new com.sk89q.jnbt.StringTag("minecraft:chest")));
            clipboard.setBlock(position, new com.sk89q.worldedit.world.block.BaseBlock(clipboard.getBlock(position), nbt));
        });
        assertLoadRejects(root);
    }

    @Test
    void entityDataIsRejected() throws Exception {
        Path root = copyDefaults();
        rewriteSchematic(root.resolve("rathaus/main.schem"), clipboard -> {
            com.sk89q.jnbt.CompoundTag nbt = new com.sk89q.jnbt.CompoundTag(Map.of(
                    "id", new com.sk89q.jnbt.StringTag("minecraft:zombie")));
            var type = new com.sk89q.worldedit.world.entity.EntityType("minecraft:zombie");
            com.sk89q.worldedit.world.entity.EntityType.REGISTRY.register(type.id(), type);
            var entity = new com.sk89q.worldedit.entity.BaseEntity(type, nbt);
            clipboard.createEntity(new com.sk89q.worldedit.util.Location(clipboard, 1.5, 1.0, 1.5), entity);
            assertFalse(clipboard.getEntities().isEmpty());
        });
        assertLoadRejects(root);
    }

    @Test
    void rotationsAndNegativeChunkFootprintsUseTheLoadedBlueprints() {
        java.util.UUID world = java.util.UUID.fromString("630b6416-1821-449b-b491-3c2338f02886");
        for (BlueprintType type : BlueprintType.values()) {
            if (type == BlueprintType.SCHMIEDE) continue;
            for (int step = 0; step < 4; step++) {
                int rotation = step * 90;
                var location = new eu.praxios.blocklords.model.BuildLocation(world, -17, 96, -17, rotation);
                Set<eu.praxios.blocklords.model.ChunkKey> expected = new java.util.HashSet<>();
                for (OffsetBlock block : catalog.blocks(type)) {
                    int[] rotated = ChunkGeometry.rotate(block.x(), block.z(), rotation);
                    expected.add(eu.praxios.blocklords.model.ChunkKey.of(
                            world, location.x() + rotated[0], location.z() + rotated[1]));
                }
                Set<eu.praxios.blocklords.model.ChunkKey> actual = new java.util.HashSet<>();
                for (int x = -4; x <= 1; x++) {
                    for (int z = -4; z <= 1; z++) {
                        var chunk = new eu.praxios.blocklords.model.ChunkKey(world, x, z);
                        if (ChunkGeometry.intersects(chunk, type, location, catalog)) actual.add(chunk);
                    }
                }
                assertEquals(expected, actual, type + " @ " + rotation);
                var pivot = catalog.metadata(type).orElseThrow().rotationCenter();
                var rotatedLocation = ChunkGeometry.rotateAroundCenter(type, location, rotation + 90, catalog);
                int[] before = ChunkGeometry.rotate(pivot.get(0), pivot.get(2), rotation);
                int[] after = ChunkGeometry.rotate(pivot.get(0), pivot.get(2), rotation + 90);
                assertEquals(location.x() + before[0], rotatedLocation.x() + after[0]);
                assertEquals(location.z() + before[1], rotatedLocation.z() + after[1]);
            }
        }
    }

    private void assertLoadRejects(Path root) {
        assertThrows(IllegalStateException.class, () -> new SchematicBlueprintLoader(root, logger, SchematicTestRegistries::createBlockData).load());
    }

    private static final class TestPlatform extends AbstractPlatform {
        @Override public com.sk89q.worldedit.world.registry.Registries getRegistries() {
            return new com.sk89q.worldedit.world.registry.Registries() {
                private final BundledRegistries bundled = BundledRegistries.getInstance();
                private final Map<String, java.util.List<com.sk89q.worldedit.registry.state.Property<?>>> properties =
                        SchematicTestRegistries.properties();
                private final com.sk89q.worldedit.world.registry.BundledBlockRegistry blocks =
                        new com.sk89q.worldedit.world.registry.BundledBlockRegistry() {
                    @Override public java.util.Collection<String> values() {
                        return SchematicTestRegistries.types();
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
        source.set("original-sha256", "6e72dd9677ac8f2a32b46e1d66097ea8da6973adb9c51c3c687475defdbda9f9");
        source.set("content-sha256", "6e72dd9677ac8f2a32b46e1d66097ea8da6973adb9c51c3c687475defdbda9f9");
        source.save(root.resolve("wohnhaus/source.yml").toFile());
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", "Wohnhaus");
        yaml.set("size", java.util.List.of(5, 5, 5));
        yaml.set("anchor", java.util.List.of(0, 0, 0));
        yaml.set("rotation-center", java.util.List.of(0, 0, 0));
        yaml.set("entrance", java.util.List.of(2, 1, 0));
        yaml.set("builder-chest", java.util.List.of(2, 1, 3));
        yaml.set("beds", java.util.List.of(
                Map.of("head", java.util.List.of(1, 1, 1), "foot", java.util.List.of(1, 1, 2)),
                Map.of("head", java.util.List.of(2, 1, 1), "foot", java.util.List.of(2, 1, 2))));
        yaml.set("build_order", "layered");
        yaml.set("expected-blocks", 102);
        yaml.set("costs.HOLZ", 32);
        yaml.set("costs.STEIN", 16);
        yaml.save(root.resolve("wohnhaus/blueprint.yml").toFile());
    }

    private void rewriteSchematic(Path path,
            java.util.function.Consumer<com.sk89q.worldedit.extent.clipboard.Clipboard> changes) throws Exception {
        var format = com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats.findByFile(path.toFile());
        assertNotNull(format);
        try (java.io.InputStream input = Files.newInputStream(path);
                var reader = format.getReader(input);
                com.sk89q.worldedit.extent.clipboard.Clipboard source = reader.read();
                com.sk89q.worldedit.extent.clipboard.Clipboard modified =
                        new com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard(source.getRegion())) {
            modified.setOrigin(source.getOrigin());
            for (var position : source.getRegion()) modified.setBlock(position, source.getBlock(position));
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
