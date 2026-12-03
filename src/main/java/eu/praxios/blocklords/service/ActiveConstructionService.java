package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.ConstructionQueueRepository;
import eu.praxios.blocklords.repository.ConstructionRepository;
import eu.praxios.blocklords.repository.OwnershipRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.util.Msg;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

public final class ActiveConstructionService {
    private final ConstructionService construction;
    private final ConstructionRepository constructionRepository;
    private final ConstructionQueueRepository queues;
    private final VillageRepository villageRepository;
    private final VillageService villages;
    private final ProtectionService protection;
    private final OwnershipRepository ownership;
    private final BlueprintCatalog blueprints;
    private final ConstructionBatchExecutor builder;
    private final TaskRunner tasks;
    private final AuditService audit;
    private final ConstructionGuideService guides;
    private final ConstructionMaterialService materials;
    private final Supplier<BlockLordsConfig> config;
    private final ConstructionHammerRecipe hammerRecipe;
    private final Map<Long, SiteState> states = new ConcurrentHashMap<>();
    private final Map<UUID, Long> nextHammerUse = new ConcurrentHashMap<>();
    private boolean closing;

    public ActiveConstructionService(JavaPlugin plugin, ConstructionService construction,
                                     ConstructionRepository constructionRepository, ConstructionQueueRepository queues,
                                     VillageRepository villageRepository, VillageService villages,
                                     ProtectionService protection, OwnershipRepository ownership,
                                     BlueprintCatalog blueprints, ConstructionBatchExecutor builder, TaskRunner tasks,
                                     AuditService audit, ConstructionGuideService guides,
                                     ConstructionMaterialService materials, Supplier<BlockLordsConfig> config) {
        this.construction = construction;
        this.constructionRepository = constructionRepository;
        this.queues = queues;
        this.villageRepository = villageRepository;
        this.villages = villages;
        this.protection = protection;
        this.ownership = ownership;
        this.blueprints = blueprints;
        this.builder = builder;
        this.tasks = tasks;
        this.audit = audit;
        this.guides = guides;
        this.materials = materials;
        this.config = config;
        this.hammerRecipe = new ConstructionHammerRecipe(plugin);
    }

    public ConstructionHammerRecipe hammerRecipe() {
        return hammerRecipe;
    }

    public void loadInitial() throws Exception {
        for (long siteId : queues.activeSiteIds()) {
            BuildSite site = constructionRepository.findSite(siteId).orElseThrow();
            states.put(siteId, new SiteState(site, queues.findBlocks(siteId), queues.baseline(siteId)));
        }
    }

    public void close() {
        closing = true;
        guides.clearAll();
        nextHammerUse.clear();
    }

    public boolean hasQueue(long siteId) {
        return states.containsKey(siteId);
    }

    public boolean isInFlight(long siteId) {
        SiteState state = states.get(siteId);
        return state != null && state.inFlight;
    }

    public boolean isPaused(long siteId) {
        SiteState state = states.get(siteId);
        return state == null || state.paused && !state.builderActive;
    }

    public ConstructionProgress progress(long siteId) {
        SiteState state = states.get(siteId);
        if (state == null) return new ConstructionProgress(0, 0, 0, null);
        return new ConstructionProgress(state.builtCount(), state.autoBuiltCount(), state.blocks.size(), state.activeY());
    }

    public void start(Player player, Village village) {
        start(player, village, false);
    }

    public void startAutomatic(Player player, Village village) {
        start(player, village, true);
    }

    private void start(Player player, Village village, boolean automatic) {
        BuildSite site = construction.selectedSite(player, village).orElse(null);
        if (site == null) {
            Msg.error(player, "Wähle zuerst eine Baustelle aus.");
            return;
        }
        Role role = villages.role(village.id(), player.getUniqueId());
        if (role != Role.LANDHERR && role != Role.GEFOLGSMANN) {
            Msg.error(player, "Nur Landherr oder Gefolgsmann dürfen den Bau starten oder fortsetzen.");
            return;
        }
        SiteState current = states.get(site.id());
        if (current != null && current.completing) return;
        if (current != null) {
            closeChestInventories(current.site);
            if (automatic) {
                current.builderActive = false;
                current.paused = false;
                Msg.info(player, current.inFlight ? "Automatischer Bau läuft bereits." : "Automatischer Bau wird fortgesetzt.");
                resumeNext(player, village, current);
            } else {
                current.builderActive = false;
                current.paused = true;
                if (!current.inFlight) {
                    reconcileWorld(player, current);
                    if (current.builtCount() == current.blocks.size()) {
                        complete(player, village, current);
                        return;
                    }
                    showPendingGuide(current);
                }
                Msg.info(player, current.inFlight
                        ? "Geführter Bau nach dem aktuellen Batch. Hammer und manuelle Hilfe bleiben möglich."
                        : "Anleitung aktiv. Hammer: /bl build hammer · Autobau: /bl build auto.");
            }
            if (!automatic) construction.onGuidedConstructionReady(player, village);
            return;
        }
        Chest chest = construction.chestFor(site);
        if (chest == null) {
            Msg.error(player, "Die Baustellenkiste fehlt oder ist nicht geladen.");
            return;
        }
        Map<ResourceType, Integer> baseline = construction.chestCounts(site);
        for (ResourceType resource : site.required().keySet()) {
            int missing = site.required().get(resource) - baseline.getOrDefault(resource, 0);
            if (missing > 0) {
                Msg.error(player, "Es fehlen noch " + missing + " " + resource.displayName() + " in der Baustellenkiste.");
                return;
            }
        }
        List<ConstructionBlock> blocks = createQueue(site);
        tasks.database(() -> {
            queues.initialize(site.id(), blocks, baseline);
            return new SiteState(site, blocks, baseline);
        }, initialized -> {
            states.put(site.id(), initialized);
            initialized.paused = !automatic;
            initialized.builderActive = false;
            construction.refresh(village.id());
            closeChestInventories(site);
            if (automatic) {
                Msg.info(player, "Automatischer Baustart: Fundament → Wände → Dach. Pause: /bl build pause.");
                resumeNext(player, village, initialized);
                return;
            }
            reconcileWorld(player, initialized);
            if (initialized.builtCount() == initialized.blocks.size()) {
                complete(player, village, initialized);
                return;
            }
            showPendingGuide(initialized);
            Msg.info(player, "Baustelle aktiv: Hologramme zeigen die aktive Lage. Hammer: /bl build hammer · Autobau: /bl build auto.");
            construction.onGuidedConstructionReady(player, village);
        }, error -> Msg.error(player, "Aktive Baustelle konnte nicht gestartet werden: " + error.getMessage()));
    }

    public boolean canAssignBuilder(long siteId) {
        SiteState state = states.get(siteId);
        return state != null && !state.completing && !state.inFlight && state.builtCount() < state.blocks.size();
    }

    public boolean startBuilder(Player player, Village village, long siteId) {
        return startBuilder(player, player.getUniqueId(), player.getName(), village, siteId);
    }

    public boolean startBuilderAutomatic(UUID responsible, String actorName, Village village, long siteId) {
        return startBuilder(org.bukkit.Bukkit.getPlayer(responsible), responsible, actorName, village, siteId);
    }

    private boolean startBuilder(Player feedback, UUID responsible, String actorName, Village village, long siteId) {
        SiteState state = states.get(siteId);
        if (state == null || state.completing) {
            builderError(feedback, "Die Baustelle ist nicht mehr aktiv.");
            return false;
        }
        if (state.inFlight) {
            builderError(feedback, "Der Builder kann erst nach dem aktuellen FAWE-Batch starten.");
            return false;
        }
        state.paused = true;
        state.builderActive = true;
        closeChestInventories(state.site);
        reconcileWorld(responsible, actorName, feedback, state);
        if (state.builtCount() == state.blocks.size()) {
            complete(feedback, responsible, responsible, actorName, null, village, state, () -> { });
            return true;
        }
        showPendingGuide(state);
        if (feedback != null) Msg.success(feedback, "Builder-Autobau aktiviert. Pause: /bl build pause.");
        return true;
    }

    private void builderError(Player feedback, String message) {
        if (feedback != null) Msg.error(feedback, message);
        else org.bukkit.Bukkit.getLogger().warning("[BlockLords] " + message);
    }

    public void pauseBuilder(long siteId) {
        SiteState state = states.get(siteId);
        if (state == null) return;
        state.builderActive = false;
        state.paused = true;
        showPendingGuide(state);
    }

    public boolean isBuilderActive(long siteId) {
        SiteState state = states.get(siteId);
        return state != null && state.builderActive && !state.completing;
    }

    public BlockLink builderTarget(long siteId) {
        SiteState state = states.get(siteId);
        if (state == null || !state.builderActive || state.completing) return null;
        ConstructionBlock target = nextPending(state);
        return target == null ? null : target.link();
    }

    public boolean isInsideFootprint(long siteId, int x, int z) {
        return isInsideFootprint(siteId, x, z, 0);
    }

    public boolean isInsideFootprint(long siteId, int x, int z, int margin) {
        SiteState state = states.get(siteId);
        return state != null && state.insideFootprint(x, z, margin);
    }

    public List<BlockLink> outsidePostCandidates(long siteId) {
        SiteState state = states.get(siteId);
        if (state == null) return List.of();
        int centerX = (state.minX + state.maxX) / 2;
        int centerZ = (state.minZ + state.maxZ) / 2;
        int y = state.site.location().y();
        return List.of(
                new BlockLink(state.site.location().world(), centerX, y, state.minZ - 2),
                new BlockLink(state.site.location().world(), centerX, y, state.maxZ + 2),
                new BlockLink(state.site.location().world(), state.minX - 2, y, centerZ),
                new BlockLink(state.site.location().world(), state.maxX + 2, y, centerZ));
    }

    public int horizontalReach(long siteId, Location post) {
        SiteState state = states.get(siteId);
        if (state == null || post.getWorld() == null || !post.getWorld().getUID().equals(state.site.location().world())) {
            return -1;
        }
        double farthest = state.blocks.stream().mapToDouble(block -> {
            double dx = post.getX() - (block.link().x() + 0.5);
            double dz = post.getZ() - (block.link().z() + 0.5);
            return dx * dx + dz * dz;
        }).max().orElse(0);
        return (int) Math.ceil(Math.sqrt(farthest) + 2);
    }

    public enum BuilderStep { BUILT, WAITING, PAUSED, COMPLETE, BLOCKED, MATERIAL }

    public BuilderStep builderStep(long siteId, UUID builderUuid) {
        SiteState state = states.get(siteId);
        if (state == null || state.completing) return BuilderStep.COMPLETE;
        if (!state.builderActive) return BuilderStep.PAUSED;
        if (state.inFlight) return BuilderStep.WAITING;
        ConstructionBlock target = nextPending(state);
        if (target == null) return state.builtCount() == state.blocks.size() ? BuilderStep.COMPLETE : BuilderStep.WAITING;
        Block block = block(target);
        if (!isReplaceable(block)) {
            markBlocked(null, null, state, target, block.getBlockData());
            state.builderActive = false;
            return BuilderStep.BLOCKED;
        }
        if (!materials.supportsNextAutomaticBlock(state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size())) {
            state.paused = true;
            state.builderActive = false;
            return BuilderStep.MATERIAL;
        }
        BlockData previous = block.getBlockData();
        block.setBlockData(target.data().clone());
        if (!matchesTarget(block.getBlockData(), target.data())) {
            block.setBlockData(previous);
            return BuilderStep.BLOCKED;
        }
        replace(state, target.withState(ConstructionBlock.State.BUILT, ConstructionBlock.Source.BUILDER, builderUuid));
        materials.reconcileBuilder(builderUuid, state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size());
        tasks.databaseVoid(() -> {
            queues.markBuilt(state.site.id(), target.ordinal(), ConstructionBlock.Source.BUILDER, builderUuid, null);
            return null;
        }, error -> fail(null, state, "Builderplatzierung konnte nicht persistiert werden", error));
        guides.remove(state.site.id(), target.link());
        audit.log(builderUuid, "Builder " + builderUuid, "CONSTRUCTION_BUILDER",
                "Baustelle #" + state.site.id() + " · " + describe(target));
        if (state.builtCount() == state.blocks.size()) return BuilderStep.COMPLETE;
        showPendingGuide(state);
        return BuilderStep.BUILT;
    }

    public void completeBuilder(Player feedback, UUID responsible, UUID builderUuid, Village village, long siteId) {
        completeBuilder(feedback, responsible, builderUuid, village, siteId, () -> { });
    }

    public void completeBuilder(Player feedback, UUID responsible, UUID builderUuid, Village village, long siteId,
                                Runnable completed) {
        SiteState state = states.get(siteId);
        if (state != null && state.builtCount() == state.blocks.size()) {
            complete(feedback, responsible, builderUuid, "Builder " + builderUuid, builderUuid, village, state, completed);
        }
    }

    public void pause(Player player, Village village) {
        BuildSite site = construction.selectedSite(player, village).orElse(null);
        if (site == null) {
            Msg.error(player, "Wähle zuerst eine Baustelle aus.");
            return;
        }
        SiteState state = states.get(site.id());
        if (state == null || state.completing) {
            Msg.error(player, "Diese Baustelle hat keinen aktiven Bauprozess.");
            return;
        }
        state.paused = true;
        state.builderActive = false;
        if (!state.inFlight) showPendingGuide(state);
        Msg.info(player, state.inFlight
                ? "Pause nach dem aktuellen Batch. Anleitung und Hammer bleiben möglich."
                : "Autobau pausiert. Anleitung: /bl build start · Autobau: /bl build auto.");
    }

    public void requestCancel(Player player, Village village, BuildSite site) {
        SiteState state = states.get(site.id());
        if (state == null) {
            construction.deleteCancelledSite(player, village, site);
            return;
        }
        state.cancelRequested = true;
        state.paused = true;
        if (state.inFlight) {
            Msg.info(player, "Abbruch wird nach dem aktuellen Batch ausgeführt.");
        } else {
            cancelNow(player, village, state);
        }
    }

    public boolean isHammer(ItemStack item) {
        return hammerRecipe.isHammer(item);
    }

    public void useHammer(Player player, ItemStack item) {
        useHammer(player, item, (Block) null);
    }

    public void useHammer(Player player, ItemStack item, org.bukkit.entity.Entity clickedEntity) {
        if (!isHammer(item)) return;
        Long siteId = guides.siteId(clickedEntity);
        if (siteId == null) {
            Msg.error(player, "Dieses Objekt gehört zu keiner BlockLords-Baustelle.");
            return;
        }
        useHammer(player, item, clickedEntity.getLocation().getBlock());
    }

    public void useHammer(Player player, ItemStack item, Block clickedBlock) {
        String binding = hammerRecipe.binding(item);
        if (binding == null) return;
        SiteState state;
        if (hammerRecipe.isUniversal(item)) {
            state = focusState(player, clickedBlock);
            if (state == null) {
                Msg.error(player, "Keine eindeutige aktive Baustelle in Klickreichweite. Klicke ihren Bauplan an oder gehe näher heran (max. 8 Blöcke).");
                return;
            }
            construction.selectSite(player, state.site);
        } else {
            long siteId;
            try {
                siteId = Long.parseLong(binding);
            } catch (NumberFormatException exception) {
                Msg.error(player, "Dieser alte Bauhammer ist ungültig. Stelle einen universellen Hammer her.");
                return;
            }
            state = states.get(siteId);
        }
        if (state == null || state.completing) {
            Msg.error(player, hammerRecipe.isUniversal(item)
                    ? "Diese Baustelle ist nicht mehr aktiv. Klicke eine andere aktive Baustelle direkt an."
                    : "Dieser Hammer gehört zur nicht mehr aktiven Baustelle #" + binding
                            + ". Stelle einen universellen Hammer her; das Rezept steht unter /bl build.");
            return;
        }
        Village village = villages.byId(state.site.villageId()).orElse(null);
        if (village == null) return;
        if (hammerRecipe.isUniversal(item) && player.isSneaking()) {
            construction.toggleBuilderFromHammer(player, village, state.site.id());
            return;
        }
        long now = player.getWorld().getGameTime();
        if (now < nextHammerUse.getOrDefault(player.getUniqueId(), 0L)) return;
        ConstructionBlock target = nextPending(state);
        if (target == null) {
            Msg.error(player, state.inFlight ? "Der aktuelle Batch läuft noch." : "Kein offener Block in dieser Lage.");
            return;
        }
        if (!protection.canBuild(player, block(target).getLocation())) {
            Msg.error(player, "Du darfst an dieser Position nicht bauen.");
            return;
        }
        Block block = block(target);
        if (!isReplaceable(block)) {
            markBlocked(player, village, state, target, block.getBlockData());
            return;
        }
        if (!materials.supportsNextAutomaticBlock(state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size())) {
            state.paused = true;
            Msg.error(player, "Das gemeinsame Material reicht für den nächsten automatischen Block nicht aus.");
            return;
        }
        BlockData previous = block.getBlockData();
        block.setBlockData(target.data().clone());
        if (!matchesTarget(block.getBlockData(), target.data())) {
            block.setBlockData(previous);
            Msg.error(player, "Der Block konnte nicht gesetzt werden. Die Position wurde nicht verändert.");
            return;
        }
        replace(state, target.withState(ConstructionBlock.State.BUILT, ConstructionBlock.Source.HAMMER, player.getUniqueId()));
        materials.reconcile(player, state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size());
        tasks.databaseVoid(() -> {
            queues.markBuilt(state.site.id(), target.ordinal(), ConstructionBlock.Source.HAMMER, player.getUniqueId(), null);
            ownership.recordPlacements(List.of(OwnershipRepository.BlockPosition.from(block)), player.getUniqueId());
            return null;
        }, error -> fail(player, state, "Hammerplatzierung konnte nicht persistiert werden", error));
        guides.remove(state.site.id(), target.link());
        nextHammerUse.put(player.getUniqueId(), now + config.get().hammerCooldownTicks());
        audit.log(player, "CONSTRUCTION_HAMMER", "Baustelle #" + state.site.id() + " · " + describe(target));
        player.sendActionBar(Component.text("Baustelle #" + state.site.id() + " · Verbaut: "
                + state.builtCount() + "/" + state.blocks.size(), NamedTextColor.GOLD));
        if (state.builtCount() == state.blocks.size()) complete(player, village, state);
        else if (state.paused) showPendingGuide(state);
        else resumeNext(player, village, state);
    }

    public boolean handlePlace(BlockPlaceEvent event) {
        BlockLink link = new BlockLink(event.getBlock().getWorld().getUID(), event.getBlock().getX(),
                event.getBlock().getY(), event.getBlock().getZ());
        SiteState state = findState(link);
        if (state == null) return false;
        Village village = villages.byId(state.site.villageId()).orElse(null);
        if (village == null) {
            event.setCancelled(true);
            return true;
        }
        ConstructionBlock target = findBlock(state, link);
        if (target == null) return false;
        if (state.completing || target.state() == ConstructionBlock.State.RESERVED) {
            event.setCancelled(true);
            Msg.error(event.getPlayer(), "Diese Position wird gerade gebaut.");
            return true;
        }
        if (target.state() == ConstructionBlock.State.BUILT) return true;
        if (!protection.canBuild(event.getPlayer(), event.getBlock().getLocation())) {
            event.setCancelled(true);
            Msg.error(event.getPlayer(), "Du darfst an dieser Position nicht bauen.");
            return true;
        }
        List<ConstructionBlock> placed = new ArrayList<>();
        placed.add(target);
        ConstructionBlock otherDoorHalf = doorCounterpart(state, target);
        if (otherDoorHalf != null && otherDoorHalf.state() != ConstructionBlock.State.BUILT) {
            if (otherDoorHalf.state() == ConstructionBlock.State.RESERVED
                    || block(otherDoorHalf).getType() != target.data().getMaterial()) {
                event.setCancelled(true);
                Msg.error(event.getPlayer(), "Die andere Türhälfte wird gerade gebaut oder ist nicht korrekt platziert.");
                return true;
            }
            placed.add(otherDoorHalf);
        }
        List<BlockData> previous = new ArrayList<>();
        for (ConstructionBlock current : placed) {
            Block block = block(current);
            previous.add(block.getBlockData());
            if (normalizeManualPlacement(block, current.data())) continue;
            for (int index = 0; index < previous.size(); index++) {
                block(placed.get(index)).setBlockData(previous.get(index), false);
            }
            event.setCancelled(true);
            Msg.error(event.getPlayer(), "Hier gehört: " + target.data().getAsString()
                    + " · nicht: " + event.getBlock().getBlockData().getAsString());
            return true;
        }
        for (ConstructionBlock current : placed) normalizeConnectedNeighbors(state, current);
        for (ConstructionBlock current : placed) {
            replace(state, current.withState(ConstructionBlock.State.BUILT, ConstructionBlock.Source.MANUAL,
                    event.getPlayer().getUniqueId()));
            tasks.databaseVoid(() -> {
                queues.markBuilt(state.site.id(), current.ordinal(), ConstructionBlock.Source.MANUAL,
                        event.getPlayer().getUniqueId(), ResourceType.from(current.data().getMaterial()).orElse(null));
                return null;
            }, error -> fail(event.getPlayer(), state, "Manuelle Platzierung konnte nicht persistiert werden", error));
            guides.remove(state.site.id(), current.link());
            audit.log(event.getPlayer(), "CONSTRUCTION_MANUAL", "Baustelle #" + state.site.id() + " · " + describe(current));
        }
        event.getPlayer().sendActionBar(Component.text("Manuell verbaut: " + state.builtCount() + "/" + state.blocks.size(),
                NamedTextColor.GOLD));
        if (state.builtCount() == state.blocks.size()) complete(event.getPlayer(), village, state);
        else if (state.paused) showPendingGuide(state);
        else resumeNext(event.getPlayer(), village, state);
        return true;
    }

    private ConstructionBlock doorCounterpart(SiteState state, ConstructionBlock target) {
        if (!(target.data() instanceof org.bukkit.block.data.type.Door door)) return null;
        int offset = door.getHalf() == org.bukkit.block.data.Bisected.Half.BOTTOM ? 1 : -1;
        BlockLink link = new BlockLink(target.link().world(), target.link().x(), target.link().y() + offset, target.link().z());
        ConstructionBlock counterpart = findBlock(state, link);
        if (counterpart == null || !(counterpart.data() instanceof org.bukkit.block.data.type.Door other)
                || other.getHalf() == door.getHalf() || counterpart.data().getMaterial() != target.data().getMaterial()) return null;
        return counterpart;
    }

    private boolean normalizeManualPlacement(Block block, BlockData target) {
        BlockData actual = block.getBlockData();
        if (matchesTarget(actual, target)) return true;
        if (actual.getMaterial() != target.getMaterial()) return false;
        boolean supported = target.getMaterial() == Material.CRAFTER
                || target instanceof org.bukkit.block.data.type.Door
                || target instanceof org.bukkit.block.data.type.Bed
                || target instanceof org.bukkit.block.data.Orientable
                || target instanceof org.bukkit.block.data.MultipleFacing
                || target instanceof org.bukkit.block.data.type.Wall
                || target instanceof org.bukkit.block.data.type.Stairs;
        if (!supported) return false;
        block.setBlockData(target.clone(), false);
        return matchesTarget(block.getBlockData(), target);
    }

    static boolean matchesTarget(BlockData actual, BlockData target) {
        if (actual.equals(target)) return true;
        if (!(actual instanceof org.bukkit.block.data.type.Door actualDoor)
                || !(target instanceof org.bukkit.block.data.type.Door targetDoor)
                || actual.getMaterial() != target.getMaterial()) return false;
        org.bukkit.block.data.type.Door normalized = (org.bukkit.block.data.type.Door) actualDoor.clone();
        normalized.setOpen(targetDoor.isOpen());
        normalized.setPowered(targetDoor.isPowered());
        return normalized.equals(targetDoor);
    }

    private void normalizeConnectedNeighbors(SiteState state, ConstructionBlock placed) {
        for (org.bukkit.block.BlockFace face : List.of(org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.EAST,
                org.bukkit.block.BlockFace.SOUTH, org.bukkit.block.BlockFace.WEST,
                org.bukkit.block.BlockFace.UP, org.bukkit.block.BlockFace.DOWN)) {
            BlockLink link = new BlockLink(placed.link().world(), placed.link().x() + face.getModX(),
                    placed.link().y() + face.getModY(), placed.link().z() + face.getModZ());
            ConstructionBlock neighbor = findBlock(state, link);
            if (neighbor == null || neighbor.state() != ConstructionBlock.State.BUILT) continue;
            boolean connected = neighbor.data() instanceof org.bukkit.block.data.MultipleFacing
                    || neighbor.data() instanceof org.bukkit.block.data.type.Wall
                    || neighbor.data() instanceof org.bukkit.block.data.type.Stairs;
            if (!connected) continue;
            Block block = block(neighbor);
            if (block.getType() == neighbor.data().getMaterial() && !block.getBlockData().equals(neighbor.data())) {
                block.setBlockData(neighbor.data().clone(), false);
            }
        }
    }

    public void handleBreak(BlockBreakEvent event) {
        BlockLink link = new BlockLink(event.getBlock().getWorld().getUID(), event.getBlock().getX(),
                event.getBlock().getY(), event.getBlock().getZ());
        if (findState(link) == null) return;
        tasks.syncLater(() -> {
            SiteState state = findState(link);
            if (state == null) return;
            Village village = villages.byId(state.site.villageId()).orElse(null);
            if (village != null) {
                reconcileWorld(event.getPlayer(), state);
                if (state.paused) showPendingGuide(state);
                else resumeNext(event.getPlayer(), village, state);
            }
        }, 1L);
    }

    public void onChunkLoad(org.bukkit.Chunk chunk) {
        guides.onChunkLoad(chunk);
    }

    public void onChunkUnload(org.bukkit.Chunk chunk) {
        guides.onChunkUnload(chunk);
    }

    private void resumeNext(Player player, Village village, SiteState state) {
        if (closing || state.paused || state.inFlight || state.completing) return;
        reconcileWorld(player, state);
        if (state.builtCount() == state.blocks.size()) {
            complete(player, village, state);
            return;
        }
        Integer activeY = state.activeY();
        if (activeY == null) return;
        List<ConstructionBlock> pending = state.blocks.stream()
                .filter(block -> block.link().y() == activeY && block.state() != ConstructionBlock.State.BUILT).toList();
        if (pending.isEmpty()) {
            state.paused = true;
            return;
        }
        for (ConstructionBlock target : pending) {
            BlockData actual = block(target).getBlockData();
            if (!actual.getMaterial().isAir() && !isReplaceable(actual.getMaterial())) {
                markBlocked(player, village, state, target, actual);
                return;
            }
        }
        List<Integer> ordinals = pending.stream().map(ConstructionBlock::ordinal).toList();
        tasks.databaseVoid(() -> {
            queues.reserve(state.site.id(), ordinals, ConstructionBlock.Source.FAWE, player.getUniqueId());
            return null;
        }, error -> fail(player, state, "Batch konnte nicht reserviert werden", error));
        state.inFlight = true;
        pending.forEach(target -> replace(state, target.withState(ConstructionBlock.State.RESERVED,
                ConstructionBlock.Source.FAWE, player.getUniqueId())));
        guides.show(state.site.id(), pending);
        List<WorldBlock> worldBlocks = pending.stream()
                .map(target -> new WorldBlock(target.link(), target.data())).toList();
        builder.pasteBatch(worldBlocks, count -> batchSucceeded(player, village, state, pending),
                error -> batchFailed(player, village, state, pending, error));
    }

    private void batchSucceeded(Player player, Village village, SiteState state, List<ConstructionBlock> pending) {
        if (!state.inFlight) return;
        state.inFlight = false;
        for (ConstructionBlock target : pending) {
            if (!matchesTarget(block(target).getBlockData(), target.data())) {
                state.paused = true;
                markBlocked(player, village, state, target, block(target).getBlockData());
                return;
            }
        }
        for (ConstructionBlock target : pending) {
            replace(state, target.withState(ConstructionBlock.State.BUILT, ConstructionBlock.Source.FAWE, player.getUniqueId()));
            tasks.databaseVoid(() -> {
                queues.markBuilt(state.site.id(), target.ordinal(), ConstructionBlock.Source.FAWE, player.getUniqueId(), null);
                return null;
            }, error -> fail(player, state, "Batch konnte nicht gebucht werden", error));
            guides.remove(state.site.id(), target.link());
        }
        materials.reconcile(player, state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size());
        audit.log(player, "CONSTRUCTION_BATCH", "Baustelle #" + state.site.id() + " · " + pending.size() + " Blöcke");
        if (state.cancelRequested) cancelNow(player, village, state);
        else if (state.builtCount() == state.blocks.size()) complete(player, village, state);
        else if (state.paused) {
            showPendingGuide(state);
            Msg.info(player, "Autobau pausiert. Anleitung: /bl build start · Autobau: /bl build auto.");
        } else resumeNext(player, village, state);
    }

    private void batchFailed(Player player, Village village, SiteState state,
                             List<ConstructionBlock> pending, Throwable error) {
        if (!state.inFlight) return;
        state.inFlight = false;
        state.paused = true;
        if (!(error instanceof TimeoutException)) {
            List<Integer> ordinals = pending.stream().map(ConstructionBlock::ordinal).toList();
            tasks.databaseVoid(() -> {
                queues.release(state.site.id(), ordinals);
                return null;
            }, releaseError -> fail(player, state, "Reservierung konnte nicht freigegeben werden", releaseError));
            pending.forEach(target -> replace(state, target.withState(ConstructionBlock.State.OPEN, null, null)));
        }
        materials.reconcile(player, state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size());
        if (state.cancelRequested) {
            cancelNow(player, village, state);
        } else {
            Msg.error(player, (error instanceof TimeoutException ? "Batch-Timeout. " : "Batch fehlgeschlagen. ")
                    + error.getMessage() + " · /bl build start zur Prüfung · /bl build auto zum automatischen Fortsetzen.");
        }
    }

    private void reconcileWorld(Player player, SiteState state) {
        reconcileWorld(player.getUniqueId(), player.getName(), player, state);
    }

    private void reconcileWorld(UUID responsible, String actorName, Player feedback, SiteState state) {
        for (ConstructionBlock target : List.copyOf(state.blocks)) {
            BlockData actual = block(target).getBlockData();
            if (matchesTarget(actual, target.data())) {
                if (target.state() != ConstructionBlock.State.BUILT) {
                    ConstructionBlock.Source source = target.source() == null ? ConstructionBlock.Source.MANUAL : target.source();
                    replace(state, target.withState(ConstructionBlock.State.BUILT, source, target.actor()));
                    tasks.databaseVoid(() -> {
                        ResourceType contribution = source == ConstructionBlock.Source.MANUAL
                                ? ResourceType.from(target.data().getMaterial()).orElse(null) : null;
                        queues.markBuilt(state.site.id(), target.ordinal(), source, target.actor(), contribution);
                        return null;
                    }, error -> fail(feedback, state, "Weltabgleich konnte nicht gebucht werden", error));
                }
            } else if (target.state() == ConstructionBlock.State.BUILT || target.state() == ConstructionBlock.State.RESERVED) {
                ConstructionBlock.State next = isReplaceable(actual.getMaterial())
                        ? ConstructionBlock.State.OPEN : ConstructionBlock.State.BLOCKED;
                replace(state, target.withState(next, null, null));
                tasks.databaseVoid(() -> {
                    queues.updateState(state.site.id(), target.ordinal(), next, null, null);
                    return null;
                }, error -> fail(feedback, state, "Weltabgleich konnte nicht gespeichert werden", error));
            }
        }
        materials.reconcile(responsible, actorName, state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size());
    }

    private void complete(Player player, Village village, SiteState state) {
        complete(player, player.getUniqueId(), player.getUniqueId(), player.getName(), null, village, state, () -> { });
    }

    private void complete(Player feedback, UUID activityActor, UUID auditActor, String auditName, UUID builderActor,
                          Village village, SiteState state, Runnable completed) {
        if (state.completing) return;
        state.completing = true;
        state.paused = true;
        state.builderActive = false;
        if (builderActor == null) {
            materials.reconcile(feedback, state.site, construction.chestFor(state.site), state.baseline,
                    state.autoBuiltCount(), state.blocks.size());
        } else {
            materials.reconcileBuilder(builderActor, state.site, construction.chestFor(state.site), state.baseline,
                    state.autoBuiltCount(), state.blocks.size());
        }
        guides.clear(state.site.id());
        int previousLevel = village.level();
        tasks.database(() -> {
            Building building = constructionRepository.completeSite(state.site.id());
            Village updated = villageRepository.addXp(village.id(), state.site.type().xp());
            construction.setCompletionFeatures(building);
            return new Completion(building, updated);
        }, completion -> {
            states.remove(state.site.id());
            construction.refresh(village.id());
            villages.updateVillage(completion.village());
            villages.markActivity(village, activityActor);
            audit.log(auditActor, auditName, "BUILDING_COMPLETED",
                    completion.building().type() + " #" + completion.building().id());
            if (feedback != null) {
                Msg.success(feedback, completion.building().type().displayName() + " fertiggestellt: " + state.builtCount() + " Blöcke.");
                int gainedXp = state.site.type().xp();
                Msg.success(feedback, "+" + gainedXp + " Dorf-XP · Gesamt " + completion.village().xp()
                        + " · Level " + completion.village().level() + ".");
                if (completion.village().level() > previousLevel) {
                    feedback.showTitle(net.kyori.adventure.title.Title.title(
                            Component.text("Dorf-Level " + completion.village().level(), NamedTextColor.GOLD),
                            Component.text("+" + gainedXp + " Dorf-XP", NamedTextColor.YELLOW)));
                    feedback.playSound(feedback.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
                } else {
                    feedback.sendActionBar(Component.text("+" + gainedXp + " Dorf-XP · " + state.site.type().displayName(),
                            NamedTextColor.GOLD));
                    feedback.playSound(feedback.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
                }
                if (state.site.type().workplace()) Msg.info(feedback, "Nächster Schritt: /bl workers öffnen.");
            }
            completed.run();
        }, error -> {
            state.completing = false;
            String message = "Abschluss konnte nicht gespeichert werden. Baustelle und Fortschritt bleiben erhalten: "
                    + error.getMessage();
            if (feedback != null) Msg.error(feedback, message);
            else Bukkit.getLogger().warning("[BlockLords] " + message);
        });
    }

    private void cancelNow(Player player, Village village, SiteState state) {
        materials.reconcile(player, state.site, construction.chestFor(state.site), state.baseline,
                state.autoBuiltCount(), state.blocks.size());
        guides.clear(state.site.id());
        states.remove(state.site.id());
        construction.deleteCancelledSite(player, village, state.site);
    }

    private List<ConstructionBlock> createQueue(BuildSite site) {
        List<ConstructionBlock> blocks = new ArrayList<>();
        var chest = blueprints.builderChest(site.type(), site.blueprintVersion());
        int ordinal = 0;
        for (var offset : blueprints.blocks(site.type(), site.blueprintVersion())) {
            if (offset.x() == chest.x() && offset.y() == chest.y() && offset.z() == chest.z()) continue;
            int[] rotated = ChunkGeometry.rotate(offset.x(), offset.z(), site.location().rotation());
            BlockLink link = new BlockLink(site.location().world(), site.location().x() + rotated[0],
                    site.location().y() + offset.y(), site.location().z() + rotated[1]);
            blocks.add(new ConstructionBlock(ordinal++, link, ConstructionService.rotateData(offset, site.location().rotation()),
                    ConstructionBlock.State.OPEN, null, null, false));
        }
        return blocks;
    }

    private void showPendingGuide(SiteState state) {
        Integer activeY = state.activeY();
        if (activeY == null) return;
        guides.show(state.site.id(), state.blocks.stream()
                .filter(block -> block.link().y() == activeY && block.state() != ConstructionBlock.State.BUILT).toList());
    }

    private void markBlocked(Player player, Village village, SiteState state, ConstructionBlock target, BlockData actual) {
        state.paused = true;
        state.builderActive = false;
        replace(state, target.withState(ConstructionBlock.State.BLOCKED, null, null));
        tasks.databaseVoid(() -> {
            queues.updateState(state.site.id(), target.ordinal(), ConstructionBlock.State.BLOCKED, null, null);
            return null;
        }, error -> fail(player, state, "Blockierte Position konnte nicht gespeichert werden", error));
        String message = "Kollision bei " + target.link().x() + "/" + target.link().y() + "/" + target.link().z()
                + ": " + actual.getMaterial() + ". Bitte Bereich freiräumen oder Block korrigieren.";
        if (player != null) Msg.error(player, message);
        else Bukkit.getLogger().warning("[BlockLords] " + message);
    }

    private ConstructionBlock nextPending(SiteState state) {
        Integer activeY = state.activeY();
        if (activeY == null) return null;
        return state.blocks.stream().filter(block -> block.link().y() == activeY
                && block.state() != ConstructionBlock.State.BUILT
                && block.state() != ConstructionBlock.State.RESERVED).findFirst().orElse(null);
    }

    private ConstructionBlock findBlock(SiteState state, BlockLink link) {
        return state.blocks.stream().filter(block -> block.link().equals(link)).findFirst().orElse(null);
    }

    private SiteState findState(BlockLink link) {
        return states.values().stream().filter(state -> findBlock(state, link) != null).findFirst().orElse(null);
    }

    private SiteState focusState(Player player, Block clickedBlock) {
        if (clickedBlock != null) {
            BlockLink clicked = new BlockLink(clickedBlock.getWorld().getUID(), clickedBlock.getX(),
                    clickedBlock.getY(), clickedBlock.getZ());
            SiteState direct = findState(clicked);
            if (direct != null) return direct;
        }
        Location location = player.getLocation();
        SiteState nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        boolean ambiguous = false;
        for (SiteState candidate : states.values()) {
            if (candidate.completing || candidate.blocks.isEmpty()
                    || !candidate.site.location().world().equals(location.getWorld().getUID())) continue;
            double distance = distanceToSite(location, candidate);
            if (distance > 64.0) continue;
            if (nearest == null || distance < nearestDistance - 0.000001) {
                nearest = candidate;
                nearestDistance = distance;
                ambiguous = false;
            } else if (Math.abs(distance - nearestDistance) <= 0.000001) {
                ambiguous = true;
            }
        }
        return ambiguous ? null : nearest;
    }

    private double distanceToSite(Location location, SiteState state) {
        int minX = state.blocks.stream().mapToInt(block -> block.link().x()).min().orElseThrow();
        int maxX = state.blocks.stream().mapToInt(block -> block.link().x()).max().orElseThrow();
        int minY = state.blocks.stream().mapToInt(block -> block.link().y()).min().orElseThrow();
        int maxY = state.blocks.stream().mapToInt(block -> block.link().y()).max().orElseThrow();
        int minZ = state.blocks.stream().mapToInt(block -> block.link().z()).min().orElseThrow();
        int maxZ = state.blocks.stream().mapToInt(block -> block.link().z()).max().orElseThrow();
        double x = axisDistance(location.getX(), minX, maxX);
        double y = axisDistance(location.getY(), minY, maxY);
        double z = axisDistance(location.getZ(), minZ, maxZ);
        return x * x + y * y + z * z;
    }

    private double axisDistance(double value, int minimum, int maximum) {
        if (value < minimum) return minimum - value;
        if (value > maximum + 1) return value - maximum - 1;
        return 0;
    }

    private Block block(ConstructionBlock block) {
        return Objects.requireNonNull(Bukkit.getWorld(block.link().world()))
                .getBlockAt(block.link().x(), block.link().y(), block.link().z());
    }

    private void replace(SiteState state, ConstructionBlock updated) {
        state.blocks.replaceAll(block -> block.ordinal() == updated.ordinal() ? updated : block);
    }

    private void closeChestInventories(BuildSite site) {
        Chest chest = construction.chestFor(site);
        if (chest == null) return;
        for (Player online : Bukkit.getOnlinePlayers()) {
            var top = online.getOpenInventory().getTopInventory();
            if (top != null && chest.getLocation().equals(top.getLocation())) online.closeInventory();
        }
    }

    private boolean isReplaceable(Block block) {
        return block.getType().isAir() || isReplaceable(block.getType());
    }

    private boolean isReplaceable(Material material) {
        return material == Material.SHORT_GRASS || material == Material.TALL_GRASS
                || material == Material.FERN || material == Material.LARGE_FERN;
    }

    private String describe(ConstructionBlock block) {
        return block.link().x() + "/" + block.link().y() + "/" + block.link().z() + " " + block.data().getMaterial();
    }

    private void fail(Player player, SiteState state, String message, Throwable error) {
        state.paused = true;
        state.builderActive = false;
        String text = message + ": " + error.getMessage() + " · Baustelle bleibt für den Weltabgleich pausiert.";
        if (player != null) Msg.error(player, text);
        else Bukkit.getLogger().warning("[BlockLords] " + text);
    }

    private static final class SiteState {
        private final BuildSite site;
        private final List<ConstructionBlock> blocks;
        private final Map<ResourceType, Integer> baseline;
        private final int minX;
        private final int maxX;
        private final int minZ;
        private final int maxZ;
        private boolean paused = true;
        private boolean builderActive;
        private boolean inFlight;
        private boolean cancelRequested;
        private boolean completing;

        private SiteState(BuildSite site, List<ConstructionBlock> blocks, Map<ResourceType, Integer> baseline) {
            this.site = site;
            this.blocks = new ArrayList<>(blocks);
            this.baseline = new EnumMap<>(ResourceType.class);
            this.baseline.putAll(baseline);
            minX = this.blocks.stream().mapToInt(block -> block.link().x()).min().orElse(site.location().x());
            maxX = this.blocks.stream().mapToInt(block -> block.link().x()).max().orElse(site.location().x());
            minZ = this.blocks.stream().mapToInt(block -> block.link().z()).min().orElse(site.location().z());
            maxZ = this.blocks.stream().mapToInt(block -> block.link().z()).max().orElse(site.location().z());
        }

        private boolean insideFootprint(int x, int z, int margin) {
            return x >= minX - margin && x <= maxX + margin && z >= minZ - margin && z <= maxZ + margin;
        }

        private int builtCount() {
            return (int) blocks.stream().filter(block -> block.state() == ConstructionBlock.State.BUILT).count();
        }

        private int autoBuiltCount() {
            return (int) blocks.stream().filter(block -> block.state() == ConstructionBlock.State.BUILT
                    && block.source() != ConstructionBlock.Source.MANUAL).count();
        }

        private Integer activeY() {
            return blocks.stream().filter(block -> block.state() != ConstructionBlock.State.BUILT)
                    .map(block -> block.link().y()).min(Integer::compareTo).orElse(null);
        }
    }

    private record Completion(Building building, Village village) {
    }
}
