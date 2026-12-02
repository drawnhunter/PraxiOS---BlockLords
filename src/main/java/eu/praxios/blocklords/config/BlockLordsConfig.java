package eu.praxios.blocklords.config;

import eu.praxios.blocklords.model.ChunkStage;
import eu.praxios.blocklords.model.MissionDefinition;
import eu.praxios.blocklords.model.MissionType;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Vollständig validierte Config; ungültige Werte verhindern einen halb aktiven Plugin-Start. */
public final class BlockLordsConfig {
    private final int radius;
    private final int maxPerPlayer;
    private final int maxPerWorld;
    private final boolean multiClaimEnabled;
    private final int nextVillageCost;
    private final int decayBlockDays;
    private final boolean requireQuest;
    private final List<ItemStack> starterItems;
    private final boolean decayEnabled;
    private final int warningDays;
    private final int restingDays;
    private final long decayCheckTicks;
    private final String databaseFile;
    private final int backupRetention;
    private final boolean bedrockForms;
    private final long scanCacheMillis;
    private final int chunksPerTick;
    private final int storageBaseCapacity;
    private final int storagePerWarehouse;
    private final int productionCycleSeconds;
    private final long productionCheckTicks;
    private final long activeWindowMillis;
    private final long offlineMaxMillis;
    private final double offlineRate;
    private final long researchDurationMillis;
    private final long residentScanTicks;
    private final boolean residentWanderEnabled;
    private final int residentWanderSoftBlocks;
    private final int residentWanderHardBlocks;
    private final boolean residentWanderHardReturn;
    private final long residentWanderCooldownTicks;
    private final int workersPerBuilding;
    private final int missionPersonalOffers;
    private final int missionVillageOffers;
    private final long missionOfferRefreshMillis;
    private final List<MissionDefinition> missionDefinitions;
    private final long immigrationWaitMillis;
    private final long immigrationRetryMillis;
    private final int immigrationFoodCost;
    private final int immigrationFirstXp;
    private final int immigrationRepeatXp;
    private final long immigrationCheckTicks;
    private final String logLevel;
    private final long actionTimeoutTicks;
    private final boolean debug;
    private final boolean chatPrefixEnabled;
    private final int initialChunkRadius;
    private final List<ChunkStage> chunkStages;
    private final boolean chunkBordersEnabled;
    private final boolean chunkBorderDefaultVisible;
    private final int chunkBorderViewDistance;
    private final long chunkBorderRefreshTicks;
    private final int chunkBorderMaxParticles;
    private final boolean plotsEnabled;
    private final int maxPersonalPerVillage;
    private final long formerAccessMillis;
    private final boolean constructionGuideEnabled;
    private final int hammerCooldownTicks;
    private final int builderIntervalTicks;
    private final int builderWorkRadius;
    private final int builderPathTimeoutTicks;

    public BlockLordsConfig(FileConfiguration config) {
        radius = positive(config, "claims.radius-blocks", 1, 256);
        maxPerPlayer = positive(config, "claims.max-per-player", 1, 100);
        maxPerWorld = positive(config, "claims.max-per-world", 1, 1000);
        multiClaimEnabled = config.getBoolean("claims.multi-claim-enabled", false);
        nextVillageCost = positive(config, "claims.next-village-cost-emeralds", 0, 4096);
        decayBlockDays = positive(config, "claims.decay-block-days", 1, 3650);
        requireQuest = config.getBoolean("founding.require-quest", true);
        starterItems = readStarterItems(config);
        decayEnabled = config.getBoolean("decay.enabled", true);
        warningDays = positive(config, "decay.warning-days", 0, 3650);
        restingDays = positive(config, "decay.resting-days", 1, 3650);
        if (restingDays <= warningDays) {
            throw new IllegalArgumentException("decay.resting-days muss größer als decay.warning-days sein.");
        }
        if (decayBlockDays <= restingDays) {
            throw new IllegalArgumentException("claims.decay-block-days muss größer als decay.resting-days sein.");
        }
        int checkMinutes = positive(config, "decay.check-interval-minutes", 1, 1440);
        decayCheckTicks = checkMinutes * 60L * 20L;
        databaseFile = config.getString("database.file", "blocklords.db");
        if (databaseFile.isBlank() || databaseFile.contains("..")) {
            throw new IllegalArgumentException("database.file ist ungültig.");
        }
        backupRetention = positive(config, "database.backup-retention", 1, 100);
        bedrockForms = config.getBoolean("ui.use-bedrock-forms", true);
        chatPrefixEnabled = config.getBoolean("chat.prefix-enabled", true);
        initialChunkRadius = positiveOrDefault(config, "chunks.initial-radius-chunks", 1, 7, 3);
        chunkStages = readChunkStages(config);
        chunkBordersEnabled = config.getBoolean("chunks.borders.enabled", true);
        chunkBorderDefaultVisible = config.getBoolean("chunks.borders.default-visible", false);
        chunkBorderViewDistance = positiveOrDefault(config, "chunks.borders.view-distance-blocks", 4, 24, 12);
        chunkBorderRefreshTicks = positiveOrDefault(config, "chunks.borders.refresh-ticks", 5, 40, 20);
        chunkBorderMaxParticles = positiveOrDefault(config, "chunks.borders.max-particles-per-player", 100, 50000, 16000);
        plotsEnabled = config.getBoolean("plots.enabled", true);
        maxPersonalPerVillage = positiveOrDefault(config, "plots.max-per-player-per-village", 1, 100, 1);
        formerAccessMillis = positiveOrDefault(config, "plots.former-access-days", 1, 365, 7) * 86_400_000L;
        scanCacheMillis = positive(config, "ui.scan-cache-seconds", 10, 3600) * 1000L;
        chunksPerTick = positive(config, "ui.chunks-per-tick", 1, 16);
        storageBaseCapacity = positive(config, "economy.storage-base-capacity", 1, 100_000_000);
        storagePerWarehouse = positive(config, "economy.storage-per-warehouse", 1, 100_000_000);
        productionCycleSeconds = positive(config, "economy.production-cycle-seconds", 30, 86_400);
        productionCheckTicks = positive(config, "economy.production-check-ticks", 20, 72_000);
        activeWindowMillis = positive(config, "economy.active-window-minutes", 1, 1440) * 60_000L;
        int offlineHours = positive(config, "economy.offline-max-hours", 0, 168);
        offlineMaxMillis = offlineHours * 3_600_000L;
        int offlinePercent = positive(config, "economy.offline-rate-percent", 0, 100);
        offlineRate = offlinePercent / 100.0;
        researchDurationMillis = positive(config, "economy.research-duration-seconds", 1, 86_400) * 1000L;
        residentScanTicks = positive(config, "residents.scan-interval-ticks", 20, 72_000);
        residentWanderEnabled = config.getBoolean("residents.wander-limit.enabled", true);
        residentWanderSoftBlocks = positiveOrDefault(config, "residents.wander-limit.soft-distance-blocks", 1, 1024, 32);
        residentWanderHardBlocks = positiveOrDefault(config, "residents.wander-limit.hard-distance-blocks", 2, 2048, 96);
        if (residentWanderHardBlocks <= residentWanderSoftBlocks) {
            throw new IllegalArgumentException("residents.wander-limit.hard-distance-blocks muss größer als soft-distance-blocks sein.");
        }
        residentWanderHardReturn = config.getBoolean("residents.wander-limit.hard-return-enabled", true);
        residentWanderCooldownTicks = positiveOrDefault(config, "residents.wander-limit.action-cooldown-ticks", 20, 7200, 100);
        workersPerBuilding = config.isInt("workers.per-building") ? positive(config, "workers.per-building", 1, 1000) : 2;
        missionPersonalOffers = positiveOrDefault(config, "missions.personal-offers", 1, 3, 2);
        missionVillageOffers = positiveOrDefault(config, "missions.village-offers", 1, 3, 1);
        missionOfferRefreshMillis = positiveOrDefault(config, "missions.offer-refresh-hours", 1, 8760, 24) * 3_600_000L;
        List<MissionDefinition> definitions = new ArrayList<>();
        for (MissionType type : MissionType.values()) {
            int target = positiveOrDefault(config, "missions.targets." + type.name(), 1, 1_000_000, type.defaultTarget());
            int xp = positiveOrDefault(config, "missions.xp." + type.name(), 0, 100_000, type.defaultXp());
            definitions.add(new MissionDefinition(type, target, xp));
        }
        missionDefinitions = List.copyOf(definitions);
        immigrationWaitMillis = positiveOrDefault(config, "immigration.wait-seconds", 30, 86_400, 300) * 1000L;
        immigrationRetryMillis = positiveOrDefault(config, "immigration.retry-seconds", 10, 86_400, 60) * 1000L;
        immigrationFoodCost = positiveOrDefault(config, "immigration.food-cost", 1, 100_000, 16);
        immigrationFirstXp = positiveOrDefault(config, "immigration.first-xp", 0, 100_000, 30);
        immigrationRepeatXp = positiveOrDefault(config, "immigration.repeat-xp", 0, 100_000, 5);
        immigrationCheckTicks = positiveOrDefault(config, "immigration.check-ticks", 20, 72_000, 100);
        constructionGuideEnabled = config.getBoolean("construction.guide-enabled", true);
        hammerCooldownTicks = positiveOrDefault(config, "construction.hammer-cooldown-ticks", 1, 200, 5);
        builderIntervalTicks = positiveOrDefault(config, "construction.builder-interval-ticks", 1, 7_200, 20);
        builderWorkRadius = positiveOrDefault(config, "construction.builder-work-radius", 2, 64, 8);
        builderPathTimeoutTicks = positiveOrDefault(config, "construction.builder-path-timeout-ticks", 20, 72_000, 100);
        logLevel = config.getString("logging.level", "INFO").toUpperCase(java.util.Locale.ROOT);
        if (!logLevel.equals("INFO") && !logLevel.equals("DEBUG")) {
            throw new IllegalArgumentException("logging.level muss INFO oder DEBUG sein.");
        }
        actionTimeoutTicks = positive(config, "logging.action-timeout-seconds", 1, 600) * 20L;
        debug = config.getBoolean("debug", false);
    }

    private int positive(FileConfiguration config, String path, int min, int max) {
        if (!config.isInt(path)) {
            throw new IllegalArgumentException("Fehlende oder ungültige Ganzzahl: " + path);
        }
        int value = config.getInt(path);
        if (value < min || value > max) {
            throw new IllegalArgumentException(path + " muss zwischen " + min + " und " + max + " liegen.");
        }
        return value;
    }

    private int positiveOrDefault(FileConfiguration config, String path, int min, int max, int defaultValue) {
        return config.get(path) == null ? defaultValue : positive(config, path, min, max);
    }

    private List<ChunkStage> readChunkStages(FileConfiguration config) {
        List<ChunkStage> stages = new ArrayList<>();
        for (Map<?, ?> entry : config.getMapList("chunks.stages")) {
            Object level = entry.get("min-level");
            Object maximum = entry.get("max-chunks");
            Object cost = entry.get("emeralds-per-chunk");
            if (!(level instanceof Number) || !(maximum instanceof Number) || !(cost instanceof Number)) {
                throw new IllegalArgumentException("Jede Chunk-Stufe benötigt min-level, max-chunks und emeralds-per-chunk.");
            }
            stages.add(new ChunkStage(((Number) level).intValue(), ((Number) maximum).intValue(),
                    ((Number) cost).intValue()));
        }
        if (stages.isEmpty()) {
            stages.addAll(List.of(new ChunkStage(1, 49, 0), new ChunkStage(2, 64, 1),
                    new ChunkStage(4, 100, 2), new ChunkStage(6, 144, 4), new ChunkStage(8, 196, 8),
                    new ChunkStage(10, 256, 16)));
        }
        int previousLevel = 0;
        int previousMaximum = 0;
        int previousCost = 0;
        for (ChunkStage stage : stages) {
            if (stage.minLevel() <= previousLevel || stage.maxChunks() <= previousMaximum
                    || stage.emeraldCost() < previousCost) {
                throw new IllegalArgumentException("Chunk-Stufen müssen aufsteigende Level, Limits und Preise haben.");
            }
            previousLevel = stage.minLevel();
            previousMaximum = stage.maxChunks();
            previousCost = stage.emeraldCost();
        }
        int initialChunks = (initialChunkRadius * 2 + 1) * (initialChunkRadius * 2 + 1);
        if (stages.getFirst().minLevel() != 1 || stages.getFirst().maxChunks() < initialChunks) {
            throw new IllegalArgumentException("Die erste Chunk-Stufe muss Level 1 und das gesamte Startgebiet abdecken.");
        }
        return List.copyOf(stages);
    }

    private List<ItemStack> readStarterItems(FileConfiguration config) {
        List<ItemStack> items = new ArrayList<>();
        for (String line : config.getStringList("founding.starter-items")) {
            String[] parts = line.split(":", 2);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Ungültiger Starter-Item-Eintrag: " + line);
            }
            Material material = Material.matchMaterial(parts[0]);
            if (material == null || !material.isItem()) {
                throw new IllegalArgumentException("Unbekanntes Starter-Item: " + parts[0]);
            }
            try {
                int amount = Integer.parseInt(parts[1]);
                if (amount < 1 || amount > material.getMaxStackSize()) {
                    throw new IllegalArgumentException("Ungültige Starter-Item-Anzahl: " + line);
                }
                items.add(new ItemStack(material, amount));
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Ungültige Starter-Item-Anzahl: " + line, exception);
            }
        }
        return List.copyOf(items);
    }

    public int radius() { return radius; }
    public int maxPerPlayer() { return maxPerPlayer; }
    public int maxPerWorld() { return maxPerWorld; }
    public boolean multiClaimEnabled() { return multiClaimEnabled; }
    public int nextVillageCost() { return nextVillageCost; }
    public int decayBlockDays() { return decayBlockDays; }
    public boolean requireQuest() { return requireQuest; }
    public List<ItemStack> starterItems() { return starterItems.stream().map(ItemStack::clone).toList(); }
    public boolean decayEnabled() { return decayEnabled; }
    public int warningDays() { return warningDays; }
    public int restingDays() { return restingDays; }
    public long decayCheckTicks() { return decayCheckTicks; }
    public String databaseFile() { return databaseFile; }
    public int backupRetention() { return backupRetention; }
    public boolean bedrockForms() { return bedrockForms; }
    public long scanCacheMillis() { return scanCacheMillis; }
    public int chunksPerTick() { return chunksPerTick; }
    public int storageBaseCapacity() { return storageBaseCapacity; }
    public int storagePerWarehouse() { return storagePerWarehouse; }
    public int productionCycleSeconds() { return productionCycleSeconds; }
    public long productionCheckTicks() { return productionCheckTicks; }
    public long activeWindowMillis() { return activeWindowMillis; }
    public long offlineMaxMillis() { return offlineMaxMillis; }
    public double offlineRate() { return offlineRate; }
    public long researchDurationMillis() { return researchDurationMillis; }
    public long residentScanTicks() { return residentScanTicks; }
    public boolean residentWanderEnabled() { return residentWanderEnabled; }
    public int residentWanderSoftBlocks() { return residentWanderSoftBlocks; }
    public int residentWanderHardBlocks() { return residentWanderHardBlocks; }
    public boolean residentWanderHardReturn() { return residentWanderHardReturn; }
    public long residentWanderCooldownTicks() { return residentWanderCooldownTicks; }
    public int workersPerBuilding() { return workersPerBuilding; }
    public int missionPersonalOffers() { return missionPersonalOffers; }
    public int missionVillageOffers() { return missionVillageOffers; }
    public long missionOfferRefreshMillis() { return missionOfferRefreshMillis; }
    public List<MissionDefinition> missionDefinitions() { return missionDefinitions; }
    public long immigrationWaitMillis() { return immigrationWaitMillis; }
    public long immigrationRetryMillis() { return immigrationRetryMillis; }
    public int immigrationFoodCost() { return immigrationFoodCost; }
    public int immigrationFirstXp() { return immigrationFirstXp; }
    public int immigrationRepeatXp() { return immigrationRepeatXp; }
    public long immigrationCheckTicks() { return immigrationCheckTicks; }
    public String logLevel() { return logLevel; }
    public long actionTimeoutTicks() { return actionTimeoutTicks; }
    public boolean debug() { return debug; }
    public boolean chatPrefixEnabled() { return chatPrefixEnabled; }
    public int initialChunkRadius() { return initialChunkRadius; }
    public List<ChunkStage> chunkStages() { return chunkStages; }
    public boolean chunkBordersEnabled() { return chunkBordersEnabled; }
    public boolean chunkBorderDefaultVisible() { return chunkBorderDefaultVisible; }
    public int chunkBorderViewDistance() { return chunkBorderViewDistance; }
    public long chunkBorderRefreshTicks() { return chunkBorderRefreshTicks; }
    public int chunkBorderMaxParticles() { return chunkBorderMaxParticles; }
    public boolean plotsEnabled() { return plotsEnabled; }
    public int maxPersonalPerVillage() { return maxPersonalPerVillage; }
    public long formerAccessMillis() { return formerAccessMillis; }
    public boolean constructionGuideEnabled() { return constructionGuideEnabled; }
    public int hammerCooldownTicks() { return hammerCooldownTicks; }
    public int builderIntervalTicks() { return builderIntervalTicks; }
    public int builderWorkRadius() { return builderWorkRadius; }
    public int builderPathTimeoutTicks() { return builderPathTimeoutTicks; }
}
