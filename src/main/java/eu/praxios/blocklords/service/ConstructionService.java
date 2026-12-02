package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.ConstructionRepository;
import eu.praxios.blocklords.repository.StorageRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;

public final class ConstructionService {
    private final ConstructionRepository repository;
    private final VillageRepository villageRepository;
    private final VillageService villages;
    private final StorageService storage;
    private final StorageRepository storageRepository;
    private final FaweBuilder builder;
    private final BlueprintCatalog blueprints;
    private final TaskRunner tasks;
    private final AuditService audit;
    private final java.util.function.Consumer<Long> missionCompletionNotifier;
    private final Map<UUID, PreviewSession> previews = new ConcurrentHashMap<>();
    private final Map<UUID, Long> selectedSites = new ConcurrentHashMap<>();
    private final Map<Long, List<BuildSite>> sites = new ConcurrentHashMap<>();
    private final Map<Long, List<Building>> buildings = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, Boolean>> features = new ConcurrentHashMap<>();

    public ConstructionService(ConstructionRepository repository, VillageRepository villageRepository,
                               VillageService villages, StorageService storage, StorageRepository storageRepository,
                               FaweBuilder builder, TaskRunner tasks, AuditService audit) {
        this(repository, villageRepository, villages, storage, storageRepository, builder, tasks, audit, ignored -> { });
    }

    public ConstructionService(ConstructionRepository repository, VillageRepository villageRepository,
                               VillageService villages, StorageService storage, StorageRepository storageRepository,
                               FaweBuilder builder, TaskRunner tasks, AuditService audit,
                               java.util.function.Consumer<Long> missionCompletionNotifier) {
        this(repository, villageRepository, villages, storage, storageRepository, builder, tasks, audit,
                missionCompletionNotifier, BlueprintCatalog.legacy());
    }

    public ConstructionService(ConstructionRepository repository, VillageRepository villageRepository,
                               VillageService villages, StorageService storage, StorageRepository storageRepository,
                               FaweBuilder builder, TaskRunner tasks, AuditService audit,
                               java.util.function.Consumer<Long> missionCompletionNotifier,
                               BlueprintCatalog blueprints) {
        this.repository = repository;
        this.villageRepository = villageRepository;
        this.villages = villages;
        this.storage = storage;
        this.storageRepository = storageRepository;
        this.builder = builder;
        this.blueprints = blueprints;
        this.tasks = tasks;
        this.audit = audit;
        this.missionCompletionNotifier = missionCompletionNotifier;
    }

    public void loadInitial(List<Village> villageList) throws Exception {
        for (Village village : villageList) {
            sites.put(village.id(), repository.findSites(village.id()));
            buildings.put(village.id(), repository.findBuildings(village.id()));
            features.put(village.id(), villageRepository.features(village.id()));
        }
    }

    public void refresh(long villageId) {
        tasks.database(() -> new CacheEntry(repository.findSites(villageId), repository.findBuildings(villageId),
                villageRepository.features(villageId)), entry -> {
            sites.put(villageId, entry.sites());
            buildings.put(villageId, entry.buildings());
            features.put(villageId, entry.features());
            storage.refresh(villageId);
        }, error -> {
            throw new IllegalStateException("Bau-Cache konnte nicht aktualisiert werden", error);
        });
    }

    public List<BuildSite> sites(long villageId) { return sites.getOrDefault(villageId, List.of()); }
    public List<Building> buildings(long villageId) { return buildings.getOrDefault(villageId, List.of()); }

    public void selectSite(Player player, BuildSite site) {
        selectedSites.put(player.getUniqueId(), site.id());
    }

    public Optional<BuildSite> selectedSite(Player player, Village village) {
        Long id = selectedSites.get(player.getUniqueId());
        return sites(village.id()).stream().filter(site -> Objects.equals(site.id(), id)).findFirst();
    }

    public Optional<Long> selectedSiteId(Player player) {
        return Optional.ofNullable(selectedSites.get(player.getUniqueId()));
    }

    public List<BlueprintType> available(Village village) {
        return available(village, features.getOrDefault(village.id(), Map.of()));
    }

    public List<BlueprintType> available(Village village, Map<String, Boolean> features) {
        return Arrays.stream(BlueprintType.values())
                .filter(type -> type.requiredLevel() <= village.level())
                .filter(type -> type.requiredResearch() == null
                        || features.getOrDefault(type.requiredResearch(), false))
                .toList();
    }

    public boolean previewInFront(Player player, Village village, BlueprintType type) {
        return previewAt(player, village, type, defaultPlacementLocation(player));
    }

    public boolean preview(Player player, Village village, BlueprintType type) {
        Block target = player.getTargetBlockExact(6);
        BuildLocation location = target != null
                ? new BuildLocation(target.getWorld().getUID(), target.getX(), target.getY() + 1, target.getZ(), rotation(player))
                : defaultPlacementLocation(player);
        return previewAt(player, village, type, location);
    }

    public boolean previewAt(Player player, Village village, BlueprintType type, BuildLocation location) {
        if (villages.role(village.id(), player.getUniqueId()) != Role.LANDHERR
                && villages.role(village.id(), player.getUniqueId()) != Role.GEFOLGSMANN) {
            Msg.error(player, "Nur Landherr oder Gefolgsmann dürfen Baupläne platzieren.");
            return false;
        }
        if (type.requiredLevel() > village.level()) {
            Msg.error(player, type.displayName() + " benötigt Dorf-Level " + type.requiredLevel() + ".");
            return false;
        }
        if (type.requiredResearch() != null
                && !features.getOrDefault(village.id(), Map.of()).getOrDefault(type.requiredResearch(), false)) {
            Msg.error(player, type.displayName() + " benötigt die abgeschlossene Bibliotheksforschung.");
            return false;
        }
        Map<Block, BlockData> original = validateAndCapture(player, village, type, location);
        if (original == null) return false;
        PreviewSession previous = previews.get(player.getUniqueId());
        if (previous != null) restore(previous);
        PreviewSession current = new PreviewSession(village.id(), type, location, original,
                player.getWorld().getGameTime() + 10);
        previews.put(player.getUniqueId(), current);
        renderPreview(player, current);
        selectedSites.remove(player.getUniqueId());
        Msg.success(player, "Vorschau für " + type.displayName() + " aktiv. Kosten: " + costText(type));
        Msg.info(player, "Nächstes: /bl build tools oder /bl build confirm.");
        return true;
    }

    public boolean movePreview(Player player) {
        PreviewSession current = previews.get(player.getUniqueId());
        if (current == null) {
            Msg.error(player, "Keine aktive Vorschau zum Verschieben.");
            return false;
        }
        Village village = villages.byId(current.villageId()).orElse(null);
        Block target = player.getTargetBlockExact(6);
        if (village == null) {
            Msg.error(player, "Die Vorschau gehört zu keinem geladenen Dorf.");
            return false;
        }
        BuildLocation location = target != null
                ? new BuildLocation(target.getWorld().getUID(), target.getX(), target.getY() + 1, target.getZ(), current.location().rotation())
                : new BuildLocation(player.getWorld().getUID(), current.location().x(), current.location().y(), current.location().z(),
                        current.location().rotation());
        return previewAt(player, village, current.type(), location);
    }

    public boolean rotatePreview(Player player, int degrees) {
        PreviewSession current = previews.get(player.getUniqueId());
        if (current == null) {
            Msg.error(player, "Keine aktive Vorschau zum Rotieren.");
            return false;
        }
        Village village = villages.byId(current.villageId()).orElse(null);
        if (village == null) return false;
        BuildLocation rotated = ChunkGeometry.rotateAroundCenter(current.type(), current.location(),
                current.location().rotation() + degrees, blueprints);
        return previewAt(player, village, current.type(), rotated);
    }

    public Village villageById(long id) {
        return villages.byId(id).orElse(null);
    }

    public boolean offsetPreview(Player player, int dx, int dy, int dz) {
        PreviewSession current = previews.get(player.getUniqueId());
        if (current == null) {
            Msg.error(player, "Keine aktive Vorschau zum Verschieben.");
            return false;
        }
        Village village = villages.byId(current.villageId()).orElse(null);
        if (village == null) return false;
        BuildLocation moved = new BuildLocation(current.location().world(), current.location().x() + dx,
                current.location().y() + dy, current.location().z() + dz, current.location().rotation());
        return previewAt(player, village, current.type(), moved);
    }

    private BuildLocation defaultPlacementLocation(Player player) {
        org.bukkit.util.Vector direction = player.getLocation().getDirection();
        direction.setY(0);
        if (direction.lengthSquared() < 0.0001) direction = player.getFacing().getDirection();
        direction.normalize().multiply(2);
        org.bukkit.Location target = player.getLocation().add(direction);
        int highest = player.getWorld().getHighestBlockYAt(target.getBlockX(), target.getBlockZ());
        int y = Math.max(player.getLocation().getBlockY(), highest + 1);
        return new BuildLocation(player.getWorld().getUID(), target.getBlockX(), y, target.getBlockZ(), rotation(player));
    }

    public boolean hasPreview(Player player) {
        return previews.containsKey(player.getUniqueId());
    }

    public long previewVillageId(Player player) {
        PreviewSession preview = previews.get(player.getUniqueId());
        return preview == null ? -1 : preview.villageId();
    }

    public BlueprintType previewType(Player player) {
        PreviewSession preview = previews.get(player.getUniqueId());
        return preview == null ? null : preview.type();
    }

    public boolean confirmPreview(Player player) {
        PreviewSession preview = previews.get(player.getUniqueId());
        if (preview == null) {
            Msg.error(player, "Du hast keine aktive Bauvorschau.");
            return false;
        }
        Village village = villages.byId(preview.villageId()).orElse(null);
        if (village == null) {
            cancelPreview(player);
            return false;
        }
        restore(preview);
        previews.remove(player.getUniqueId());
        if (validateAndCapture(player, village, preview.type(), preview.location(), preview) == null) return false;
        BlockLink chest = builderChest(player, village, preview);
        if (chest == null) return false;
        tasks.database(() -> repository.createSite(village.id(), preview.type(), preview.location(), player.getUniqueId(), chest,
                blueprints.version(preview.type())), site -> {
            restore(preview);
            if (!placeChest(site)) {
                tasks.databaseVoid(() -> {
                    repository.deleteSite(site.id());
                    return null;
                }, error -> Msg.error(player, "Baustellen-Rollback fehlgeschlagen: " + error.getMessage()));
                Msg.error(player, "Baustellenkiste konnte nicht im hinteren Innenraum platziert werden.");
                return;
            }
            selectedSites.put(player.getUniqueId(), site.id());
            refresh(village.id());
            audit.log(player, "BUILD_SITE_CREATED", "#" + site.id() + " " + site.type() + " mit Baustellenkiste");
            Msg.success(player, "Baustelle #" + site.id() + " für " + site.type().displayName() + " angelegt.");
            Msg.info(player, "Nächstes: /bl build contribute oder /bl build fund. Danach /bl build start.");
        }, error -> Msg.error(player, "Baustelle konnte nicht angelegt werden: " + error.getMessage()));
        return true;
    }

    private BlockLink builderChest(Player player, Village village, PreviewSession preview) {
        var chest = blueprints.builderChest(preview.type());
        int[] rotated = rotate(chest.x(), chest.z(), preview.location().rotation());
        Block block = player.getWorld().getBlockAt(preview.location().x() + rotated[0],
                preview.location().y() + chest.y(), preview.location().z() + rotated[1]);
        if (!block.getWorld().getUID().equals(preview.location().world())
                || !villages.contains(village.id(), block.getWorld().getUID(), block.getX(), block.getZ())) {
            Msg.error(player, "Die Kiste im hinteren Innenraum würde den Dorf-Claim verlassen.");
            return null;
        }
        if (!block.getType().isAir() && !isReplaceableGrass(block.getType())) {
            Msg.error(player, "Die Kistenposition im hinteren Innenraum ist belegt: " + block.getX() + "/" + block.getY()
                    + "/" + block.getZ() + ". Bitte dort freiräumen.");
            return null;
        }
        boolean insideBuilding = blueprints.blocks(preview.type()).stream()
                .anyMatch(offset -> matches(block, preview.location(), offset));
        if (insideBuilding && chest.data() == null) {
            Msg.error(player, "Die Kistenposition liegt innerhalb des Gebäudes. Bitte den Eingangsbereich freiräumen.");
            return null;
        }
        return new BlockLink(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
    }

    public void cancelPreview(Player player) {
        PreviewSession preview = previews.remove(player.getUniqueId());
        if (preview != null) {
            restore(preview);
            Msg.info(player, "Bauvorschau verworfen; keine Blöcke wurden verändert.");
        }
    }

    public void contribute(Player player, Village village) {
        BuildSite site = selectedSite(player, village).orElse(null);
        if (site == null) {
            Msg.error(player, "Wähle zuerst eine Baustelle aus.");
            return;
        }
        if (hasActiveQueue(site.id())) {
            Msg.error(player, "Während des aktiven Baus ist die Baustellenkiste für direkte Einzahlungen gesperrt.");
            return;
        }
        Chest chest = chestFor(site);
        if (chest == null) {
            Msg.error(player, "Die Baustellenkiste fehlt oder ist nicht geladen. Bitte Admin prüfen lassen.");
            return;
        }
        Map<ResourceType, Integer> removed = removeNeeded(player, site, chestCounts(site));
        if (removed.isEmpty()) {
            Msg.error(player, "Dein Inventar enthält kein benötigtes Restmaterial: " + remainingText(site));
            return;
        }
        Map<ResourceType, Integer> accepted = putIntoChest(chest, site, removed);
        removed.forEach((resource, original) -> {
            int missing = original - accepted.getOrDefault(resource, 0);
            if (missing > 0) give(player, resource, missing);
        });
        Map<ResourceType, Integer> updatedCounts = Map.copyOf(chestCounts(site));
        tasks.database(() -> {
            for (var entry : accepted.entrySet()) {
                repository.recordContribution(site.id(), player.getUniqueId(), entry.getKey(), entry.getValue());
            }
            repository.reconcileFromChest(site.id(), updatedCounts);
            return accepted;
        }, confirmed -> {
            refresh(village.id());
            if (!confirmed.isEmpty()) missionCompletionNotifier.accept(village.id());
            villages.markActivity(village, player.getUniqueId());
            audit.log(player, "BUILD_CONTRIBUTION", "Baustellenkiste #" + site.id() + " " + confirmed);
            Msg.success(player, "Material in Baustellenkiste #" + site.id() + " geliefert: " + confirmed);
            repositoryStatus(player, site.id());
        }, error -> Msg.error(player, "Material liegt in der Kiste, aber der Status konnte nicht gespeichert werden: " + error.getMessage()));
    }

    public void fund(Player player, Village village) {
        BuildSite site = selectedSite(player, village).orElse(null);
        if (site == null) {
            Msg.error(player, "Wähle zuerst eine Baustelle aus.");
            return;
        }
        if (hasActiveQueue(site.id())) {
            Msg.error(player, "Während des aktiven Baus ist die Baustellenkiste für direkte Einzahlungen gesperrt.");
            return;
        }
        Chest chest = chestFor(site);
        if (chest == null) {
            Msg.error(player, "Die Baustellenkiste fehlt oder ist nicht geladen.");
            return;
        }
        Map<ResourceType, Integer> counts = chestCounts(site);
        tasks.database(() -> {
            Map<ResourceType, Integer> withdrawn = new EnumMap<>(ResourceType.class);
            for (ResourceType resource : site.required().keySet()) {
                int remaining = site.required().get(resource) - counts.getOrDefault(resource, 0);
                int actual = storageRepository.withdraw(village.id(), player.getUniqueId(), resource, remaining);
                if (actual > 0) withdrawn.put(resource, actual);
            }
            return withdrawn;
        }, withdrawn -> {
            Map<ResourceType, Integer> accepted = putIntoChest(chest, site, withdrawn);
            Map<ResourceType, Integer> updatedCounts = Map.copyOf(chestCounts(site));
            tasks.database(() -> {
                withdrawn.forEach((resource, original) -> {
                    int missing = original - accepted.getOrDefault(resource, 0);
                    if (missing > 0) {
                        try {
                            storageRepository.refund(village.id(), player.getUniqueId(), resource, missing, storage.capacity(village.id()));
                        } catch (Exception exception) {
                            throw new RuntimeException(exception);
                        }
                    }
                });
                for (var entry : accepted.entrySet()) {
                    repository.recordContribution(site.id(), player.getUniqueId(), entry.getKey(), entry.getValue());
                }
                repository.reconcileFromChest(site.id(), updatedCounts);
                return accepted;
            }, confirmed -> {
                refresh(village.id());
                storage.refresh(village.id());
                if (!confirmed.isEmpty()) missionCompletionNotifier.accept(village.id());
                villages.markActivity(village, player.getUniqueId());
                audit.log(player, "BUILD_STORAGE_FUNDING", "Baustellenkiste #" + site.id() + " " + confirmed);
                Msg.success(player, "Dorfvorrat in die Baustellenkiste übertragen: " + confirmed);
                repositoryStatus(player, site.id());
            }, error -> Msg.error(player, "Baustellenübertragung fehlgeschlagen: " + error.getMessage()));
        }, error -> Msg.error(player, "Dorfvorrat konnte nicht verwendet werden: " + error.getMessage()));
    }

    private ActiveConstructionService active;
    private BuilderService builders;

    public void setActiveConstruction(ActiveConstructionService active) {
        this.active = active;
    }

    public void setBuilderService(BuilderService builders) {
        this.builders = builders;
    }

    public boolean hasActiveQueue(long siteId) {
        return active != null && active.hasQueue(siteId);
    }

    public boolean isConstructionPaused(long siteId) {
        return active == null || active.isPaused(siteId);
    }

    public ConstructionProgress constructionProgress(long siteId) {
        return active == null ? new ConstructionProgress(0, 0, 0, null) : active.progress(siteId);
    }

    public void start(Player player, Village village) {
        if (active == null) {
            Msg.error(player, "Die aktive Baustelle ist nicht initialisiert.");
            return;
        }
        active.start(player, village);
    }

    void onGuidedConstructionReady(Player player, Village village) {
        if (builders != null) builders.dispatchAutomatic(player, player.getUniqueId(), village, true);
    }

    public void startAutomatic(Player player, Village village) {
        if (active == null) {
            Msg.error(player, "Die aktive Baustelle ist nicht initialisiert.");
            return;
        }
        if (selectedSite(player, village).isEmpty()) {
            Msg.error(player, "Wähle zuerst eine Baustelle aus.");
            return;
        }
        if (builders != null && builders.startSelectedAutomatic(player, village)) return;
        Msg.error(player, "Dieser Baustelle ist kein Builder zugewiesen. Weise zuerst einen Builder zu; FAWE ist nur über den berechtigten Testbefehl verfügbar.");
    }

    public void startFaweAutomatic(Player player, Village village) {
        if (!player.hasPermission("blocklords.fawe")) {
            Msg.error(player, "Dafür fehlt dir die Berechtigung blocklords.fawe.");
            return;
        }
        if (active == null) {
            Msg.error(player, "Die aktive Baustelle ist nicht initialisiert.");
            return;
        }
        long siteId = selectedSite(player, village).map(BuildSite::id).orElse(-1L);
        audit.log(player, "ADMIN_FAWE_AUTOBUILD", "Baustelle #" + siteId);
        active.startAutomatic(player, village);
    }

    public void toggleBuilderFromHammer(Player player, Village village, long siteId) {
        Role role = villages.role(village.id(), player.getUniqueId());
        if (role != Role.LANDHERR && role != Role.GEFOLGSMANN) {
            Msg.error(player, "Nur Landherr oder Gefolgsmann dürfen den Builder pausieren oder fortsetzen.");
            return;
        }
        BuilderAssignment assignment = builders == null ? null : builders.assignmentForSite(siteId).orElse(null);
        if (assignment == null) {
            Msg.error(player, "Sneak+Rechtsklick steuert nur Builder. Dieser Baustelle ist kein Builder zugewiesen.");
            return;
        }
        if (active != null && active.isBuilderActive(siteId)) {
            active.pauseBuilder(siteId);
            Msg.success(player, "Builder für Baustelle #" + siteId + " pausiert. Der Bauhütten-Auto-Schalter bleibt unverändert.");
            return;
        }
        if (!builders.startSelectedAutomatic(player, village)) {
            Msg.error(player, "Wähle die Baustelle erneut aus, um den Builder fortzusetzen.");
        }
    }

    public void pause(Player player, Village village) {
        if (active != null) active.pause(player, village);
    }

    public ConstructionHammerRecipe hammerRecipe() {
        return active == null ? null : active.hammerRecipe();
    }

    public void cancelSite(Player player, Village village, long siteId) {
        Role role = villages.role(village.id(), player.getUniqueId());
        if (role != Role.LANDHERR && role != Role.GEFOLGSMANN) {
            Msg.error(player, "Nur Landherr oder Gefolgsmann dürfen Baustellen abbrechen.");
            return;
        }
        BuildSite site = selectedSite(player, village).filter(candidate -> candidate.id() == siteId)
                .orElseGet(() -> sites(village.id()).stream().filter(candidate -> candidate.id() == siteId).findFirst().orElse(null));
        if (site == null) {
            Msg.error(player, "Baustelle #" + siteId + " gehört nicht zu diesem Dorf.");
            return;
        }
        if (active != null && active.hasQueue(site.id())) {
            active.requestCancel(player, village, site);
            return;
        }
        if (site.status() == BuildSite.Status.BUILDING) {
            Msg.error(player, "Diese Baustelle wird bereits gebaut. Warte auf Abschluss oder Fehlermeldung.");
            return;
        }
        deleteCancelledSite(player, village, site);
    }

    void deleteCancelledSite(Player player, Village village, BuildSite site) {
        Chest chest = chestFor(site);
        List<ItemStack> items = chest == null ? List.of() : Arrays.stream(chest.getInventory().getContents())
                .filter(Objects::nonNull).map(ItemStack::clone).toList();
        Block chestBlock = chestBlock(site);
        tasks.database(() -> {
            repository.deleteSite(site.id());
            return true;
        }, deleted -> {
            items.forEach(item -> player.getInventory().addItem(item).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left)));
            if (chestBlock != null && chestBlock.getType() == Material.CHEST) chestBlock.setType(Material.AIR);
            selectedSites.remove(player.getUniqueId());
            refresh(village.id());
            audit.log(player, "BUILD_SITE_CANCELLED", "Baustelle #" + site.id() + " " + site.type());
            Msg.success(player, "Baustelle #" + site.id() + " abgebrochen. Das gesamte Kistenmaterial wurde zurückgegeben.");
        }, error -> Msg.error(player, "Baustelle konnte nicht abgebrochen werden: " + error.getMessage()));
    }

    public org.bukkit.Location jobSiteLocation(Building building) {
        Material jobMaterial = switch (building.type()) {
            case FARM, FARM_II -> Material.COMPOSTER;
            case MINE, MINE_II -> Material.SMITHING_TABLE;
            case BAUHUETTE -> Material.CRAFTER;
            default -> null;
        };
        if (jobMaterial == null) return null;
        var job = blueprints.jobSite(building.type(), building.blueprintVersion(), jobMaterial);
        org.bukkit.World world = Bukkit.getWorld(building.location().world());
        if (world == null) return null;
        int[] rotated = rotate(job.x(), job.z(), building.location().rotation());
        return new org.bukkit.Location(world, building.location().x() + rotated[0] + 0.5,
                building.location().y() + job.y(), building.location().z() + rotated[1] + 0.5);
    }

    public List<BuildingBed> beds(Building building) {
        List<BuildingBed> result = new ArrayList<>();
        for (OffsetBlock offset : blueprints.blocks(building.type(), building.blueprintVersion())) {
            if (!(offset.data() instanceof org.bukkit.block.data.type.Bed bed)
                    || bed.getPart() != org.bukkit.block.data.type.Bed.Part.FOOT) continue;
            int[] position = rotate(offset.x(), offset.z(), building.location().rotation());
            org.bukkit.block.data.type.Bed rotated = (org.bukkit.block.data.type.Bed)
                    rotateData(offset, building.location().rotation());
            BlockLink foot = new BlockLink(building.location().world(), building.location().x() + position[0],
                    building.location().y() + offset.y(), building.location().z() + position[1]);
            BlockLink head = new BlockLink(foot.world(), foot.x() + rotated.getFacing().getModX(),
                    foot.y() + rotated.getFacing().getModY(), foot.z() + rotated.getFacing().getModZ());
            result.add(new BuildingBed(foot, head));
        }
        return List.copyOf(result);
    }

    public Optional<Building> building(long id) {
        return buildings.values().stream().flatMap(List::stream).filter(building -> building.id() == id).findFirst();
    }

    private void repositoryStatus(Player player, long siteId) {
        tasks.database(() -> repository.findSite(siteId), optional -> optional.ifPresent(site ->
                Msg.info(player, site.complete() ? "Baustelle bereit: /bl build start" : "Restmaterial: " + remainingText(site))),
                error -> Msg.error(player, "Baustellenstatus konnte nicht gelesen werden."));
    }

    private void repositorySafeReady(long siteId) {
        tasks.databaseVoid(() -> {
            repository.markReady(siteId);
            return null;
        }, error -> {
            throw new IllegalStateException("Baustelle konnte nicht zurückgesetzt werden", error);
        });
    }

    void setCompletionFeatures(Building building) throws Exception {
        switch (building.type()) {
            case RATHAUS -> villageRepository.setFeature(building.villageId(), "TOWN_HALL", true);
            case WOHNHAUS, WOHNHAUS_II -> villageRepository.setFeature(building.villageId(), "HOUSING", true);
            case FARM, FARM_II -> {
                villageRepository.setFeature(building.villageId(), "FOOD_STABLE", true);
                villageRepository.setFeature(building.villageId(), "PRODUCTION", true);
            }
            case MINE, MINE_II -> villageRepository.setFeature(building.villageId(), "PRODUCTION", true);
            case BIBLIOTHEK -> villageRepository.setFeature(building.villageId(), "LIBRARY", true);
            default -> { }
        }
    }

    private Map<Block, BlockData> validateAndCapture(Player player, Village village, BlueprintType type, BuildLocation location) {
        return validateAndCapture(player, village, type, location, null);
    }

    private Map<Block, BlockData> validateAndCapture(Player player, Village village, BlueprintType type,
                                                     BuildLocation location, PreviewSession ownPreview) {
        Map<Block, BlockData> original = new LinkedHashMap<>();
        Map<BlockLink, BuildSite> existingBlocks = existingSiteBlocks();
        for (eu.praxios.blocklords.model.OffsetBlock offset : blueprints.blocks(type)) {
            int[] rotated = rotate(offset.x(), offset.z(), location.rotation());
            Block block = Objects.requireNonNull(player.getWorld()).getBlockAt(location.x() + rotated[0],
                    location.y() + offset.y(), location.z() + rotated[1]);
            if (!block.getWorld().getUID().equals(location.world()) || !villages.contains(village.id(), location.world(), block.getX(), block.getZ())) {
                Msg.error(player, "Der Bauplan würde den Dorf-Claim verlassen.");
                return null;
            }
            if (villages.personalAt(block.getLocation())
                    .filter(plot -> !plot.owner().equals(player.getUniqueId())).isPresent()) {
                Msg.error(player, "Der Bauplan würde eine persönliche Parzelle eines anderen Spielers schneiden.");
                return null;
            }
            BlockLink target = new BlockLink(location.world(), block.getX(), block.getY(), block.getZ());
            BuildSite overlap = existingBlocks.get(target);
            if (overlap != null) {
                Msg.error(player, "Überlappung mit Baustelle #" + overlap.id() + " bei " + block.getX() + "/"
                        + block.getY() + "/" + block.getZ() + ". Bitte Abstand halten oder die andere Baustelle abbrechen.");
                return null;
            }
            if (!block.getType().isAir() && !isReplaceableGrass(block.getType())
                    && !isOwnPreviewGhost(block, offset, location, ownPreview)) {
                Msg.error(player, "Kollision bei " + block.getX() + "/" + block.getY() + "/" + block.getZ()
                        + ": " + block.getType() + ". Bitte Bereich freiräumen.");
                return null;
            }
            original.put(block, block.getBlockData());
        }
        return original;
    }

    private Map<BlockLink, BuildSite> existingSiteBlocks() {
        Map<BlockLink, BuildSite> occupied = new HashMap<>();
        for (BuildSite site : sites.values().stream().flatMap(List::stream).toList()) {
            for (var offset : blueprints.blocks(site.type(), site.blueprintVersion())) {
                int[] rotated = rotate(offset.x(), offset.z(), site.location().rotation());
                BlockLink link = new BlockLink(site.location().world(), site.location().x() + rotated[0],
                        site.location().y() + offset.y(), site.location().z() + rotated[1]);
                occupied.putIfAbsent(link, site);
            }
        }
        return occupied;
    }

    private boolean isReplaceableGrass(Material material) {
        return material == Material.SHORT_GRASS || material == Material.TALL_GRASS
                || material == Material.FERN || material == Material.LARGE_FERN;
    }

    private boolean isOwnPreviewGhost(Block block, eu.praxios.blocklords.model.OffsetBlock offset,
                                      BuildLocation location, PreviewSession preview) {
        if (preview == null || !preview.original().containsKey(block)) return false;
        return matches(block, location, offset) && block.getBlockData().equals(rotateData(offset, location.rotation()));
    }

    private boolean placeChest(BuildSite site) {
        Block block = chestBlock(site);
        if (block == null || !block.getType().isAir() && !isReplaceableGrass(block.getType())) return false;
        var modelChest = blueprints.builderChest(site.type(), site.blueprintVersion());
        if (modelChest.data() == null) block.setType(Material.CHEST);
        else block.setBlockData(rotateData(modelChest, site.location().rotation()), false);
        if (!(block.getState() instanceof Chest chest)) return false;
        chest.customName(net.kyori.adventure.text.Component.text("Baustelle · " + site.type().displayName()));
        chest.update(true, false);
        return true;
    }

    private Block chestBlock(BuildSite site) {
        return chestBlock(site.location(), site.chest());
    }

    private Block chestBlock(Building building) {
        return chestBlock(building.location(), building.chest());
    }

    private Block chestBlock(BuildLocation location, BlockLink chest) {
        if (chest != null) {
            org.bukkit.World world = Bukkit.getWorld(chest.world());
            return world == null ? null : world.getBlockAt(chest.x(), chest.y(), chest.z());
        }
        org.bukkit.World world = Bukkit.getWorld(location.world());
        if (world == null) return null;
        int[] rotated = rotate(4, 4, location.rotation());
        return world.getBlockAt(location.x() + rotated[0], location.y() + 1, location.z() + rotated[1]);
    }

    private com.sk89q.worldedit.math.BlockVector3 chestVector(BuildSite site) {
        Block block = chestBlock(site);
        return block == null ? null : com.sk89q.worldedit.math.BlockVector3.at(block.getX(), block.getY(), block.getZ());
    }

    Chest chestFor(BuildSite site) {
        Block block = chestBlock(site);
        if (block == null || block.getType() != Material.CHEST) return null;
        return block.getState() instanceof Chest chest ? chest : null;
    }

    public Optional<BuildSite> siteAtChest(Block block) {
        return sites.values().stream().flatMap(List::stream)
                .filter(site -> sameBlock(chestBlock(site), block)).findFirst();
    }

    public Optional<Building> buildingAtChest(Block block) {
        return buildings.values().stream().flatMap(List::stream)
                .filter(building -> sameBlock(chestBlock(building), block)).findFirst();
    }

    private boolean sameBlock(Block first, Block second) {
        return first != null && second != null && first.getWorld().equals(second.getWorld())
                && first.getX() == second.getX() && first.getY() == second.getY() && first.getZ() == second.getZ();
    }

    Map<ResourceType, Integer> chestCounts(BuildSite site) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Kistenzugriff muss im Hauptthread erfolgen");
        }
        Chest chest = chestFor(site);
        if (chest == null) return Map.of();
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        for (ItemStack item : chest.getInventory().getContents()) {
            if (item == null) continue;
            ResourceType.from(item.getType()).ifPresent(resource -> counts.merge(resource, item.getAmount(), Integer::sum));
        }
        return counts;
    }

    private Map<ResourceType, Integer> putIntoChest(Chest chest, BuildSite site, Map<ResourceType, Integer> items) {
        Map<ResourceType, Integer> accepted = new EnumMap<>(ResourceType.class);
        Map<ResourceType, Integer> current = chestCounts(site);
        items.forEach((resource, offered) -> {
            int remaining = Math.max(0, site.required().getOrDefault(resource, 0) - current.getOrDefault(resource, 0));
            int requested = Math.min(offered, remaining);
            if (requested <= 0) return;
            Map<Integer, ItemStack> left = chest.getInventory().addItem(new ItemStack(resource.canonicalItem(), requested));
            int actual = requested - left.values().stream().mapToInt(ItemStack::getAmount).sum();
            if (actual > 0) accepted.put(resource, actual);
        });
        return accepted;
    }

    private Map<ResourceType, Integer> commitMaterials(Chest chest, BuildSite site) {
        Map<ResourceType, Integer> committed = new EnumMap<>(ResourceType.class);
        for (var entry : site.required().entrySet()) {
            int remaining = entry.getValue();
            for (ItemStack item : chest.getInventory().getContents()) {
                if (item == null || !entry.getKey().accepts(item.getType())) continue;
                int take = Math.min(remaining, item.getAmount());
                item.setAmount(item.getAmount() - take);
                remaining -= take;
                committed.merge(entry.getKey(), take, Integer::sum);
                if (item.getAmount() <= 0) item.setAmount(0);
                if (remaining == 0) break;
            }
            if (remaining > 0) return null;
        }
        return committed;
    }

    private void returnMaterials(Chest chest, Map<ResourceType, Integer> committed) {
        committed.forEach((resource, amount) -> {
            Map<Integer, ItemStack> left = chest.getInventory().addItem(new ItemStack(resource.canonicalItem(), amount));
            left.values().forEach(item -> chest.getWorld().dropItemNaturally(chest.getLocation(), item));
        });
    }

    private String remainingFromCounts(BuildSite site, Map<ResourceType, Integer> counts) {
        return site.required().keySet().stream()
                .filter(resource -> counts.getOrDefault(resource, 0) < site.required().get(resource))
                .map(resource -> (site.required().get(resource) - counts.getOrDefault(resource, 0)) + " " + resource.displayName())
                .reduce((left, right) -> left + ", " + right).orElse("bereit");
    }

    private Map<ResourceType, Integer> removeNeeded(Player player, BuildSite site, Map<ResourceType, Integer> chestCounts) {
        Map<ResourceType, Integer> removed = new EnumMap<>(ResourceType.class);
        ItemStack[] contents = player.getInventory().getContents();
        for (ResourceType resource : site.required().keySet()) {
            int remaining = site.required().get(resource) - chestCounts.getOrDefault(resource, 0);
            if (remaining <= 0) continue;
            for (int slot = 0; slot < contents.length && remaining > 0; slot++) {
                ItemStack item = contents[slot];
                if (item == null || !resource.accepts(item.getType())) continue;
                int take = Math.min(remaining, item.getAmount());
                remaining -= take;
                removed.merge(resource, take, Integer::sum);
                if (take >= item.getAmount()) player.getInventory().setItem(slot, null);
                else item.setAmount(item.getAmount() - take);
            }
        }
        return removed;
    }

    private void give(Player player, ResourceType resource, int amount) {
        while (amount > 0) {
            int stack = Math.min(64, amount);
            Map<Integer, ItemStack> left = player.getInventory().addItem(new ItemStack(resource.canonicalItem(), stack));
            left.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            amount -= stack;
        }
    }

    public void refreshPreview(Player player) {
        PreviewSession current = previews.get(player.getUniqueId());
        if (current == null || !player.getWorld().getUID().equals(current.location().world())) return;
        long gameTime = player.getWorld().getGameTime();
        if (gameTime < current.nextRefresh()) return;
        renderPreview(player, current);
        previews.put(player.getUniqueId(), new PreviewSession(current.villageId(), current.type(), current.location(),
                current.original(), gameTime + 10));
    }

    private void renderPreview(Player player, PreviewSession preview) {
        Map<Location, BlockData> changes = new LinkedHashMap<>();
        preview.original().forEach((block, data) -> changes.put(block.getLocation(),
                blueprints.blocks(preview.type()).stream()
                        .filter(offset -> matches(block, preview.location(), offset)).findFirst()
                        .map(offset -> rotateData(offset, preview.location().rotation())).orElse(data)));
        player.sendMultiBlockChange(changes);
    }

    private void restore(PreviewSession preview) {
        preview.original().forEach((block, data) -> {
            if (block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) {
                for (Player online : block.getWorld().getPlayers()) {
                    online.sendBlockChange(block.getLocation(), data);
                }
            }
        });
    }

    private String costText(BlueprintType type) {
        return type.cost().entrySet().stream().map(entry -> entry.getValue() + " " + entry.getKey().displayName())
                .reduce((a, b) -> a + ", " + b).orElse("kostenlos");
    }

    private String remainingText(BuildSite site) {
        return site.required().keySet().stream().filter(resource -> site.remaining(resource) > 0)
                .map(resource -> site.remaining(resource) + " " + resource.displayName())
                .reduce((a, b) -> a + ", " + b).orElse("bereit");
    }

    static BlockData rotateData(eu.praxios.blocklords.model.OffsetBlock offset, int rotation) {
        BlockData data = offset.data().clone();
        int steps = ((rotation % 360) + 360) % 360 / 90;
        if (data instanceof org.bukkit.block.data.type.Crafter crafter) {
            org.bukkit.block.Orientation orientation = crafter.getOrientation();
            for (int step = 0; step < steps; step++) orientation = rotate(orientation);
            crafter.setOrientation(orientation);
        }
        if (data instanceof Directional directional) {
            directional.setFacing(rotate(directional.getFacing(), steps));
        }
        if (data instanceof org.bukkit.block.data.Orientable orientable && steps % 2 == 1) {
            orientable.setAxis(switch (orientable.getAxis()) {
                case X -> org.bukkit.Axis.Z;
                case Z -> org.bukkit.Axis.X;
                case Y -> org.bukkit.Axis.Y;
            });
        }
        if (data instanceof org.bukkit.block.data.type.Wall wall) {
            Map<BlockFace, org.bukkit.block.data.type.Wall.Height> heights = new EnumMap<>(BlockFace.class);
            for (BlockFace face : List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)) {
                heights.put(face, wall.getHeight(face));
            }
            heights.forEach((face, height) -> wall.setHeight(rotate(face, steps), height));
        } else if (data instanceof org.bukkit.block.data.MultipleFacing multiple) {
            Set<BlockFace> faces = Set.copyOf(multiple.getFaces());
            for (BlockFace face : List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)) {
                if (multiple.getAllowedFaces().contains(face)) multiple.setFace(face, false);
            }
            for (BlockFace face : faces) {
                BlockFace rotated = rotate(face, steps);
                if (multiple.getAllowedFaces().contains(rotated)) multiple.setFace(rotated, true);
            }
        }
        return data;
    }

    private static BlockFace rotate(BlockFace face, int steps) {
        BlockFace rotated = face;
        for (int step = 0; step < steps; step++) {
            rotated = switch (rotated) {
                case NORTH -> BlockFace.EAST;
                case EAST -> BlockFace.SOUTH;
                case SOUTH -> BlockFace.WEST;
                case WEST -> BlockFace.NORTH;
                default -> rotated;
            };
        }
        return rotated;
    }

    private static org.bukkit.block.Orientation rotate(org.bukkit.block.Orientation orientation) {
        return switch (orientation) {
            case NORTH_UP -> org.bukkit.block.Orientation.EAST_UP;
            case EAST_UP -> org.bukkit.block.Orientation.SOUTH_UP;
            case SOUTH_UP -> org.bukkit.block.Orientation.WEST_UP;
            case WEST_UP -> org.bukkit.block.Orientation.NORTH_UP;
            case UP_NORTH -> org.bukkit.block.Orientation.UP_EAST;
            case UP_EAST -> org.bukkit.block.Orientation.UP_SOUTH;
            case UP_SOUTH -> org.bukkit.block.Orientation.UP_WEST;
            case UP_WEST -> org.bukkit.block.Orientation.UP_NORTH;
            case DOWN_NORTH -> org.bukkit.block.Orientation.DOWN_EAST;
            case DOWN_EAST -> org.bukkit.block.Orientation.DOWN_SOUTH;
            case DOWN_SOUTH -> org.bukkit.block.Orientation.DOWN_WEST;
            case DOWN_WEST -> org.bukkit.block.Orientation.DOWN_NORTH;
        };
    }

    private boolean matches(Block block, BuildLocation location, eu.praxios.blocklords.model.OffsetBlock offset) {
        int[] rotated = rotate(offset.x(), offset.z(), location.rotation());
        return block.getX() == location.x() + rotated[0] && block.getY() == location.y() + offset.y()
                && block.getZ() == location.z() + rotated[1];
    }

    private static int rotation(Player player) {
        float yaw = player.getLocation().getYaw();
        return switch (Math.floorMod(Math.round(yaw / 90f), 4)) {
            case 0 -> 0;
            case 1 -> 90;
            case 2 -> 180;
            default -> 270;
        };
    }

    private static int[] rotate(int x, int z, int rotation) {
        return ChunkGeometry.rotate(x, z, rotation);
    }

    private record PreviewSession(long villageId, BlueprintType type, BuildLocation location, Map<Block, BlockData> original,
                                  long nextRefresh) {
    }

    private record CacheEntry(List<BuildSite> sites, List<Building> buildings, Map<String, Boolean> features) {
    }

    private record Completion(Building building, Village village) {
    }
}
