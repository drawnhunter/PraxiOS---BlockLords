package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.ResearchRepository;
import eu.praxios.blocklords.repository.StorageRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ResearchService {
    public static final String WOHNHAUS_II = "WOHNHAUS_II";
    public static final String FARM_II = "FARM_II";
    public static final String MINE_II = "MINE_II";
    public static final Map<ResourceType, Integer> WOHNHAUS_II_COST = Map.of(
            ResourceType.HOLZ, 32, ResourceType.STEIN, 16, ResourceType.SMARAGD, 8);
    private static final List<ResearchDefinition> DEFINITIONS = List.of(
            new ResearchDefinition(WOHNHAUS_II, "Wohnhaus II", 3, null, BlueprintType.WOHNHAUS_II, WOHNHAUS_II_COST),
            new ResearchDefinition(FARM_II, "Farm II", 4, BlueprintType.FARM, BlueprintType.FARM_II, WOHNHAUS_II_COST),
            new ResearchDefinition(MINE_II, "Mine II", 4, BlueprintType.MINE, BlueprintType.MINE_II, WOHNHAUS_II_COST));

    private final JavaPlugin plugin;
    private final Supplier<BlockLordsConfig> config;
    private final ResearchRepository repository;
    private final VillageRepository villagesRepository;
    private final StorageRepository storage;
    private final VillageService villages;
    private final ConstructionService construction;
    private final TaskRunner tasks;
    private final AuditService audit;
    private final Map<Long, List<ResearchProject>> projects = new ConcurrentHashMap<>();
    private BukkitTask task;

    public ResearchService(JavaPlugin plugin, Supplier<BlockLordsConfig> config, ResearchRepository repository,
                           VillageRepository villagesRepository, StorageRepository storage, VillageService villages,
                           ConstructionService construction, TaskRunner tasks, AuditService audit) {
        this.plugin = plugin;
        this.config = config;
        this.repository = repository;
        this.villagesRepository = villagesRepository;
        this.storage = storage;
        this.villages = villages;
        this.construction = construction;
        this.tasks = tasks;
        this.audit = audit;
    }

    public void loadInitial(List<Village> villageList) throws Exception {
        for (Village village : villageList) projects.put(village.id(), repository.find(village.id()));
    }

    public void start() {
        stop();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::checkDue, 100L, 100L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public List<ResearchProject> projects(long villageId) { return projects.getOrDefault(villageId, List.of()); }
    public List<ResearchDefinition> definitions() { return DEFINITIONS; }
    public Optional<ResearchDefinition> definition(String key) {
        return DEFINITIONS.stream().filter(definition -> definition.key().equals(key)).findFirst();
    }

    public static String costText(ResearchDefinition definition) {
        return definition.cost().entrySet().stream().map(entry -> entry.getValue() + " " + entry.getKey().displayName())
                .reduce((left, right) -> left + ", " + right).orElse("keine");
    }

    public void refresh(long villageId) {
        tasks.database(() -> repository.find(villageId), list -> projects.put(villageId, list), error -> {
            throw new IllegalStateException("Forschung konnte nicht geladen werden", error);
        });
    }

    public void startResearch(Player player, Village village) {
        startResearch(player, village, WOHNHAUS_II);
    }

    public void startResearch(Player player, Village village, String key) {
        Role role = villages.role(village.id(), player.getUniqueId());
        if (role != Role.LANDHERR && role != Role.GEFOLGSMANN) {
            Msg.error(player, "Nur Landherr oder Gefolgsmann dürfen Forschung starten.");
            return;
        }
        ResearchDefinition definition = definition(key).orElse(null);
        if (definition == null) {
            Msg.error(player, "Unbekannte Forschung: " + key);
            return;
        }
        boolean library = construction.buildings(village.id()).stream()
                .anyMatch(building -> building.type() == BlueprintType.BIBLIOTHEK);
        if (!library) {
            Msg.error(player, "Baue zuerst eine Bibliothek.");
            return;
        }
        if (village.level() < definition.requiredLevel()) {
            Msg.error(player, definition.displayName() + " benötigt Dorf-Level " + definition.requiredLevel() + ".");
            return;
        }
        if (definition.requiredBuilding() != null && construction.buildings(village.id()).stream()
                .noneMatch(building -> building.type() == definition.requiredBuilding())) {
            Msg.error(player, "Baue zuerst: " + definition.requiredBuilding().displayName() + ".");
            return;
        }
        tasks.database(() -> repository.startWithCost(village.id(), definition.key(), config.get().researchDurationMillis(),
                definition.cost(), player.getUniqueId(), storage), project -> {
            refresh(village.id());
            villages.markActivity(village, player.getUniqueId());
            audit.log(player, "RESEARCH_STARTED", definition.key() + " Dorf #" + village.id());
            Msg.success(player, "Forschung " + definition.displayName() + " gestartet. Abschluss in "
                    + (config.get().researchDurationMillis() / 1000) + " Sekunden.");
        }, error -> Msg.error(player, "Forschung konnte nicht gestartet werden: " + error.getMessage()));
    }

    private void checkDue() {
        tasks.database(() -> {
            List<ResearchProject> due = repository.due(System.currentTimeMillis());
            for (ResearchProject project : due) {
                repository.complete(project.id());
                villagesRepository.setFeature(project.villageId(), "RESEARCH_" + project.key(), true);
            }
            return due;
        }, due -> {
            for (long villageId : due.stream().map(ResearchProject::villageId).collect(java.util.stream.Collectors.toSet())) {
                refresh(villageId);
                construction.refresh(villageId);
                Village village = villages.byId(villageId).orElse(null);
                Player owner = village == null ? null : plugin.getServer().getPlayer(village.owner());
                if (owner == null) continue;
                due.stream().filter(project -> project.villageId() == villageId).forEach(project -> {
                    String name = definition(project.key()).map(ResearchDefinition::displayName).orElse(project.key());
                    Msg.success(owner, "Forschung " + name + " abgeschlossen; neuer Bauplan verfügbar.");
                });
            }
        }, error -> {
            throw new IllegalStateException("Fällige Forschung konnte nicht gelesen werden", error);
        });
    }

    public record ResearchDefinition(String key, String displayName, int requiredLevel,
                                     BlueprintType requiredBuilding, BlueprintType unlockedBuilding,
                                     Map<ResourceType, Integer> cost) {
        public ResearchDefinition {
            cost = Map.copyOf(cost);
        }
    }
}
