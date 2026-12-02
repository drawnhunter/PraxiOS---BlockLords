package eu.praxios.blocklords.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockLordsConfigTest {
    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void missingWorkerLimitUsesTwoForExistingConfigs() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("workers.per-building", null);
        assertEquals(2, new BlockLordsConfig(yaml).workersPerBuilding());
    }

    @Test
    void invalidWorkerLimitIsRejected() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("workers.per-building", 0);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
    }

    @Test
    void missingMissionSectionUsesDefaultsForExistingConfigs() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("missions", null);
        BlockLordsConfig config = new BlockLordsConfig(yaml);
        assertEquals(2, config.missionPersonalOffers());
        assertEquals(1, config.missionVillageOffers());
        assertEquals(86_400_000L, config.missionOfferRefreshMillis());
        assertEquals(4, config.missionDefinitions().size());
        assertTrue(config.missionDefinitions().stream().allMatch(definition ->
                definition.target() == definition.type().defaultTarget() && definition.xp() == definition.type().defaultXp()));
    }

    @Test
    void invalidMissionValuesAreRejected() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("missions.targets.HOLZ_32", 0);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
        yaml.set("missions.targets.HOLZ_32", 32);
        yaml.set("missions.xp.HOLZ_32", -1);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
        yaml.set("missions.xp.HOLZ_32", 20);
        yaml.set("missions.personal-offers", 0);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
    }

    @Test
    void missingImmigrationSectionUsesDefaults() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("immigration", null);
        BlockLordsConfig config = new BlockLordsConfig(yaml);
        assertEquals(300_000L, config.immigrationWaitMillis());
        assertEquals(60_000L, config.immigrationRetryMillis());
        assertEquals(16, config.immigrationFoodCost());
        assertEquals(30, config.immigrationFirstXp());
        assertEquals(5, config.immigrationRepeatXp());
        assertEquals(100L, config.immigrationCheckTicks());
    }

    @Test
    void invalidImmigrationValuesAreRejected() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("immigration.food-cost", 0);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
        yaml.set("immigration.food-cost", 16);
        yaml.set("immigration.wait-seconds", 1);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
    }

    @Test
    void missingBorderSectionUsesDefaultsForExistingConfigs() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("chunks.borders", null);
        BlockLordsConfig config = new BlockLordsConfig(yaml);
        assertTrue(config.chunkBordersEnabled());
        assertFalse(config.chunkBorderDefaultVisible());
        assertEquals(12, config.chunkBorderViewDistance());
        assertEquals(20L, config.chunkBorderRefreshTicks());
        assertEquals(16000, config.chunkBorderMaxParticles());
    }

    @Test
    void missingConstructionSectionUsesDefaults() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("construction", null);
        BlockLordsConfig config = new BlockLordsConfig(yaml);
        assertTrue(config.constructionGuideEnabled());
        assertEquals(5, config.hammerCooldownTicks());
        assertEquals(20, config.builderIntervalTicks());
        assertEquals(8, config.builderWorkRadius());
        assertEquals(100, config.builderPathTimeoutTicks());
    }

    @Test
    void invalidBuilderIntervalIsRejected() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("construction.builder-interval-ticks", 0);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
    }

    @Test
    void invalidHammerCooldownIsRejected() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("construction.hammer-cooldown-ticks", 0);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
    }

    @Test
    void missingWanderLimitUsesSafeDefaults() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("residents.wander-limit", null);
        BlockLordsConfig config = new BlockLordsConfig(yaml);
        assertTrue(config.residentWanderEnabled());
        assertEquals(32, config.residentWanderSoftBlocks());
        assertEquals(96, config.residentWanderHardBlocks());
        assertTrue(config.residentWanderHardReturn());
        assertEquals(100L, config.residentWanderCooldownTicks());
    }

    @Test
    void invalidWanderLimitOrderIsRejected() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("residents.wander-limit.soft-distance-blocks", 100);
        yaml.set("residents.wander-limit.hard-distance-blocks", 50);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
    }

    @Test
    void invalidBorderValuesAreRejected() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File("src/main/resources/config.yml"));
        yaml.set("chunks.borders.view-distance-blocks", 3);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
        yaml.set("chunks.borders.view-distance-blocks", 12);
        yaml.set("chunks.borders.refresh-ticks", 4);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
        yaml.set("chunks.borders.refresh-ticks", 10);
        yaml.set("chunks.borders.max-particles-per-player", 99);
        assertThrows(IllegalArgumentException.class, () -> new BlockLordsConfig(yaml));
    }
}
