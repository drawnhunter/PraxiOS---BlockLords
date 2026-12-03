package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.*;
import eu.praxios.blocklords.repository.BuilderAssignmentRepository;
import eu.praxios.blocklords.repository.BuilderWorkplaceRepository;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class BuilderService {
    public enum Status { ZUGEWIESEN, UNTERWEGS, BAUT, WEG_BLOCKIERT, PAUSIERT, BEWOHNER_FEHLT, MATERIAL_FEHLT, FERTIG, SCHLAEFT }

    private final JavaPlugin plugin;
    private final Supplier<BlockLordsConfig> config;
    private final BuilderAssignmentRepository assignmentRepository;
    private final BuilderWorkplaceRepository workplaceRepository;
    private final WorkerService workers;
    private final ResidentService residents;
    private final ConstructionService construction;
    private final ActiveConstructionService active;
    private final VillageService villages;
    private final AuditService audit;
    private final TaskRunner tasks;
    private final Predicate<Villager> sleepDetector;
    private final PathControl paths;
    private final Map<Long, BuilderAssignment> bySite = new HashMap<>();
    private final Map<Long, BuilderAssignment> byWorker = new HashMap<>();
    private final Map<Long, BuilderWorkplace> workplaces = new HashMap<>();
    private final Map<Long, Status> statuses = new HashMap<>();
    private final Map<Long, RuntimeState> runtime = new HashMap<>();
    private final Map<Long, AutomaticDispatch> automaticDispatches = new HashMap<>();
    private BukkitTask task;
    private boolean closing;

    interface PathControl {
        boolean hasPath(Villager villager);
        boolean moveTo(Villager villager, Location target);
        default void target(Villager villager, Location target) { }
        default void arrived(Villager villager) { stop(villager); }
        void stop(Villager villager);
    }

    private static final class PaperPathControl implements PathControl {
        private final com.destroystokyo.paper.entity.ai.GoalKey<Villager> key;
        private final Map<UUID, BuilderMovementGoal> goals = new HashMap<>();

        private PaperPathControl(JavaPlugin plugin) {
            key = com.destroystokyo.paper.entity.ai.GoalKey.of(Villager.class,
                    new org.bukkit.NamespacedKey(plugin, "builder_work"));
        }

        public boolean hasPath(Villager villager) { return villager.getPathfinder().hasPath(); }
        public boolean moveTo(Villager villager, Location target) { return villager.getPathfinder().moveTo(target); }

        public void target(Villager villager, Location target) {
            BuilderMovementGoal goal = goals.computeIfAbsent(villager.getUniqueId(),
                    ignored -> new BuilderMovementGoal(villager));
            goal.target = target.clone();
            if (!Bukkit.getMobGoals().hasGoal(villager, key)) Bukkit.getMobGoals().addGoal(villager, 0, goal);
        }

        public void arrived(Villager villager) {
            villager.getPathfinder().stopPathfinding();
        }

        public void stop(Villager villager) {
            BuilderMovementGoal goal = goals.remove(villager.getUniqueId());
            if (goal != null) {
                goal.target = null;
                Bukkit.getMobGoals().removeGoal(villager, goal);
            }
            villager.getPathfinder().stopPathfinding();
        }

        private final class BuilderMovementGoal implements com.destroystokyo.paper.entity.ai.Goal<Villager> {
            private final Villager villager;
            private Location target;

            private BuilderMovementGoal(Villager villager) {
                this.villager = villager;
            }

            public boolean shouldActivate() {
                return target != null && !villager.isSleeping() && villager.getPose() != org.bukkit.entity.Pose.SLEEPING;
            }

            public boolean shouldStayActive() {
                return shouldActivate();
            }

            public void start() {
                if (target != null) villager.getPathfinder().moveTo(target);
            }

            public void tick() {
                if (!shouldActivate()) return;
                if (!villager.getWorld().equals(target.getWorld())
                        || villager.getLocation().distanceSquared(target) > 4) {
                    if (!villager.getPathfinder().hasPath()) villager.getPathfinder().moveTo(target);
                } else if (villager.getPathfinder().hasPath()) {
                    villager.getPathfinder().stopPathfinding();
                }
            }

            public void stop() {
                villager.getPathfinder().stopPathfinding();
            }

            public com.destroystokyo.paper.entity.ai.GoalKey<Villager> getKey() {
                return key;
            }

            public java.util.EnumSet<com.destroystokyo.paper.entity.ai.GoalType> getTypes() {
                return java.util.EnumSet.of(com.destroystokyo.paper.entity.ai.GoalType.MOVE);
            }
        }
    }

    private static final class AutomaticDispatch {
        private Player feedback;
        private UUID responsible;
        private boolean notifyUnavailable;
        private boolean running;
    }

    public BuilderService(JavaPlugin plugin, Supplier<BlockLordsConfig> config,
                          BuilderAssignmentRepository assignmentRepository,
                          BuilderWorkplaceRepository workplaceRepository, WorkerService workers, ResidentService residents,
                          ConstructionService construction, ActiveConstructionService active, VillageService villages,
                          AuditService audit, TaskRunner tasks) {
        this(plugin, config, assignmentRepository, workplaceRepository, workers, residents, construction, active,
                villages, audit, tasks, villager -> villager.isSleeping()
                        || villager.getPose() == org.bukkit.entity.Pose.SLEEPING, new PaperPathControl(plugin));
    }

    BuilderService(JavaPlugin plugin, Supplier<BlockLordsConfig> config,
                   BuilderAssignmentRepository assignmentRepository,
                   BuilderWorkplaceRepository workplaceRepository, WorkerService workers, ResidentService residents,
                   ConstructionService construction, ActiveConstructionService active, VillageService villages,
                   AuditService audit, TaskRunner tasks, Predicate<Villager> sleepDetector) {
        this(plugin, config, assignmentRepository, workplaceRepository, workers, residents, construction, active,
                villages, audit, tasks, sleepDetector, new PaperPathControl(plugin));
    }

    BuilderService(JavaPlugin plugin, Supplier<BlockLordsConfig> config,
                   BuilderAssignmentRepository assignmentRepository,
                   BuilderWorkplaceRepository workplaceRepository, WorkerService workers, ResidentService residents,
                   ConstructionService construction, ActiveConstructionService active, VillageService villages,
                   AuditService audit, TaskRunner tasks, Predicate<Villager> sleepDetector, PathControl paths) {
        this.plugin = plugin;
        this.config = config;
        this.assignmentRepository = assignmentRepository;
        this.workplaceRepository = workplaceRepository;
        this.workers = workers;
        this.residents = residents;
        this.construction = construction;
        this.active = active;
        this.villages = villages;
        this.audit = audit;
        this.tasks = tasks;
        this.sleepDetector = sleepDetector;
        this.paths = paths;
    }

    public void loadInitial() throws Exception {
        replaceAssignments(assignmentRepository.all());
        workplaces.clear();
        workplaces.putAll(workplaceRepository.all());
    }

    public void start() {
        if (task != null) task.cancel();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 5L, 5L);
    }

    public void close() {
        closing = true;
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (BuilderAssignment assignment : List.copyOf(bySite.values())) stopAssignedPath(assignment);
        runtime.clear();
    }

    public boolean autoEnabled(long buildingId) {
        BuilderWorkplace workplace = workplaces.get(buildingId);
        return workplace != null && workplace.autoEnabled();
    }

    public Optional<BuilderAssignment> assignmentForSite(long siteId) {
        return Optional.ofNullable(bySite.get(siteId));
    }

    public Optional<BuilderAssignment> assignmentForWorker(long workerId) {
        return Optional.ofNullable(byWorker.get(workerId));
    }

    public Status status(long workerId) {
        return statuses.getOrDefault(workerId, Status.ZUGEWIESEN);
    }

    public String statusLabel(long workerId) {
        Status status = status(workerId);
        return status == Status.SCHLAEFT ? "Schläft – arbeitet nach dem Aufwachen weiter" : status.name();
    }

    public int intervalTicks() {
        return config.get().builderIntervalTicks();
    }

    public void assign(Player player, Village village, long siteId, long workerId, Runnable refreshed) {
        if (!canManage(player, village)) return;
        BuildSite site = construction.sites(village.id()).stream().filter(candidate -> candidate.id() == siteId)
                .findFirst().orElse(null);
        Worker worker = worker(village.id(), workerId);
        if (site == null || !active.hasQueue(siteId)) {
            Msg.error(player, "Starte zuerst die geführte Baustelle.");
            return;
        }
        if (worker == null || worker.job() != Worker.Job.BUILDER) {
            Msg.error(player, "Dieser Arbeiter ist kein freier Builder dieses Dorfs.");
            return;
        }
        String builderLabel = builderLabel(village.id(), worker);
        tasks.database(() -> assignmentRepository.assign(siteId, workerId, player.getUniqueId()), assignment -> {
            putAssignment(assignment);
            statuses.put(workerId, Status.ZUGEWIESEN);
            audit.log(player, "BUILDER_ASSIGNED", "Baustelle #" + siteId + " · " + builderLabel
                    + " · Worker-ID #" + workerId);
            Msg.success(player, builderLabel + " zugewiesen. Auto wird über die Bauhüttenkiste aktiviert.");
            if (autoEnabled(worker.buildingId())) startAssignment(player, village, assignment);
            refreshed.run();
        }, error -> Msg.error(player, "Builder konnte nicht zugewiesen werden: " + error.getMessage()));
    }

    public void unassign(Player player, Village village, long siteId, Runnable refreshed) {
        if (!canManage(player, village)) return;
        BuilderAssignment assignment = bySite.get(siteId);
        if (assignment == null) {
            Msg.error(player, "Diese Baustelle hat keinen zugewiesenen Builder.");
            return;
        }
        Worker worker = worker(village.id(), assignment.workerId());
        String builderLabel = worker == null ? "Builder (Worker-ID #" + assignment.workerId() + ")"
                : builderLabel(village.id(), worker);
        tasks.database(() -> assignmentRepository.removeSite(siteId), removed -> {
            stopAssignedPath(assignment);
            active.pauseBuilder(siteId);
            runtime.remove(siteId);
            removeAssignment(siteId);
            statuses.remove(assignment.workerId());
            audit.log(player, "BUILDER_UNASSIGNED", "Baustelle #" + siteId + " · " + builderLabel
                    + " · Worker-ID #" + assignment.workerId());
            Msg.success(player, builderLabel + ": Auftrag gelöst. Die Arbeitsstelle in der Bauhütte bleibt erhalten.");
            refreshed.run();
        }, error -> Msg.error(player, "Builder-Auftrag konnte nicht gelöst werden: " + error.getMessage()));
    }

    public void setAuto(Player player, Village village, long buildingId, boolean enabled, Runnable refreshed) {
        if (!canManage(player, village)) return;
        Building building = construction.building(buildingId).orElse(null);
        if (building == null || building.villageId() != village.id() || building.type() != BlueprintType.BAUHUETTE) {
            Msg.error(player, "Gebäude #" + buildingId + " ist keine Bauhütte dieses Dorfs.");
            return;
        }
        tasks.database(() -> workplaceRepository.setAuto(buildingId, enabled, player.getUniqueId()), workplace -> {
            workplaces.put(buildingId, workplace);
            int affected = 0;
            for (Worker worker : workers.workers(village.id())) {
                if (worker.buildingId() != buildingId) continue;
                BuilderAssignment assignment = byWorker.get(worker.id());
                if (assignment == null) continue;
                if (enabled) {
                    if (startAssignment(player, village, assignment)) affected++;
                } else {
                    stopAssignedPath(assignment);
                    active.pauseBuilder(assignment.siteId());
                    runtime.remove(assignment.siteId());
                    statuses.put(worker.id(), Status.PAUSIERT);
                    affected++;
                }
            }
            audit.log(player, enabled ? "BUILDER_AUTO_ENABLED" : "BUILDER_AUTO_DISABLED", "Bauhütte #" + buildingId);
            Msg.success(player, "Build auto " + (enabled ? "aktiviert" : "deaktiviert") + " für Bauhütte #" + buildingId
                    + " · Aufträge: " + affected + ".");
            if (enabled) dispatchAutomatic(player, player.getUniqueId(), village, true);
            refreshed.run();
        }, error -> Msg.error(player, "Build auto konnte nicht geändert werden: " + error.getMessage()));
    }

    public boolean startSelectedAutomatic(Player player, Village village) {
        BuildSite site = construction.selectedSite(player, village).orElse(null);
        if (site == null) return false;
        BuilderAssignment assignment = bySite.get(site.id());
        if (assignment == null) {
            if (!active.hasQueue(site.id())) {
                Msg.error(player, "Starte zuerst die geführte Baustelle.");
            } else if (!active.canAssignBuilder(site.id())) {
                Msg.error(player, "Diese Baustelle kann derzeit keinen neuen Builder-Auftrag aufnehmen.");
            } else {
                dispatchAutomatic(player, player.getUniqueId(), village, true);
            }
            return true;
        }
        Worker worker = worker(village.id(), assignment.workerId());
        if (worker == null) {
            Msg.error(player, "Der zugewiesene Builder ist nicht mehr vorhanden.");
            return true;
        }
        if (!autoEnabled(worker.buildingId())) {
            Msg.error(player, "Der zugewiesene Builder gehört zu Bauhütte #" + worker.buildingId()
                    + "; deren Build auto ist aus. Kistenschalter oder /bl build auto " + worker.buildingId() + " true verwenden.");
            return true;
        }
        startAssignment(player, village, assignment);
        return true;
    }

    public void dispatchAutomatic(Player feedback, UUID responsible, Village village, boolean notifyUnavailable) {
        AutomaticDispatch dispatch = automaticDispatches.computeIfAbsent(village.id(), ignored -> new AutomaticDispatch());
        dispatch.feedback = feedback;
        dispatch.responsible = responsible;
        dispatch.notifyUnavailable |= notifyUnavailable;
        if (dispatch.running) return;
        dispatch.running = true;
        dispatchNext(village, dispatch);
    }

    private void dispatchNext(Village village, AutomaticDispatch dispatch) {
        if (closing) {
            automaticDispatches.remove(village.id());
            return;
        }
        BuildSite site = construction.sites(village.id()).stream()
                .filter(candidate -> !bySite.containsKey(candidate.id()) && active.canAssignBuilder(candidate.id()))
                .min(java.util.Comparator.comparingLong(BuildSite::id)).orElse(null);
        if (site == null) {
            automaticDispatches.remove(village.id());
            return;
        }
        Player feedback = dispatch.feedback;
        UUID responsible = dispatch.responsible;
        boolean notifyUnavailable = dispatch.notifyUnavailable;
        tasks.database(() -> assignmentRepository.assignAutomatic(site.id(), responsible), selected -> {
            if (closing) {
                automaticDispatches.remove(village.id());
                return;
            }
            if (selected.isEmpty()) {
                if (notifyUnavailable && feedback != null) {
                    dispatch.notifyUnavailable = false;
                    Msg.info(feedback, "Kein freier Builder mit aktiviertem Bauhütten-Auto verfügbar. "
                            + "Die Anleitung und manuelle Zuweisung bleiben möglich.");
                }
            } else {
                BuilderAssignment assignment = selected.orElseThrow();
                putAssignment(assignment);
                Worker worker = worker(village.id(), assignment.workerId());
                if (worker == null) {
                    statuses.put(assignment.workerId(), Status.BEWOHNER_FEHLT);
                } else {
                    String builderLabel = builderLabel(village.id(), worker);
                    String actorName = "Builder-Auto " + responsible;
                    statuses.put(worker.id(), Status.ZUGEWIESEN);
                    audit.log(responsible, actorName, "BUILDER_AUTO_ASSIGNED", "Baustelle #" + site.id()
                            + " · " + builderLabel + " · Worker-ID #" + worker.id() + " · Bauhütte #" + worker.buildingId());
                    if (feedback != null) {
                        Msg.success(feedback, builderLabel + " aus Bauhütte #" + worker.buildingId()
                                + " wurde Baustelle #" + site.id() + " automatisch zugewiesen.");
                    }
                    if (autoEnabled(worker.buildingId())) {
                        startAssignment(feedback, responsible, actorName, village, assignment);
                    } else {
                        statuses.put(worker.id(), Status.PAUSIERT);
                    }
                }
            }
            dispatchNext(village, dispatch);
        }, error -> {
            automaticDispatches.remove(village.id());
            String message = "Automatische Builder-Zuweisung für Baustelle #" + site.id()
                    + " fehlgeschlagen: " + error.getMessage();
            if (feedback != null) Msg.error(feedback, message);
            else Bukkit.getLogger().warning("[BlockLords] " + message);
        });
    }

    public void callBuilder(Player player, Village village, long siteId) {
        if (!canManage(player, village)) return;
        BuilderAssignment assignment = bySite.get(siteId);
        if (assignment == null) {
            Msg.error(player, "Diese Baustelle hat keinen Builder.");
            return;
        }
        Worker worker = worker(village.id(), assignment.workerId());
        Villager villager = worker == null ? null : villager(worker);
        if (worker == null || villager == null) {
            Msg.error(player, "Der Builder ist nicht geladen oder nicht mehr vorhanden.");
            return;
        }
        if (!autoEnabled(worker.buildingId())) {
            Msg.error(player, "Aktiviere zuerst Build auto in Bauhütte #" + worker.buildingId() + ".");
            return;
        }
        if (!active.isBuilderActive(siteId) && !active.startBuilder(player, village, siteId)) return;
        BlockLink target = active.builderTarget(siteId);
        Location stand = target == null ? null : builderPost(site(siteId), villager, null);
        if (stand == null) {
            Msg.error(player, "Kein sicherer Bauposten außerhalb des Gebäudes gefunden. Halte den Bodenbereich frei.");
            return;
        }
        if (!villager.teleport(stand)) {
            Msg.error(player, "Der Builder konnte nicht zum Bauposten teleportiert werden.");
            return;
        }
        runtime.put(siteId, new RuntimeState());
        statuses.put(worker.id(), Status.UNTERWEGS);
        Msg.success(player, "Builder wurde zum Bauposten gerufen.");
    }

    private boolean startAssignment(Player player, Village village, BuilderAssignment assignment) {
        return startAssignment(player, player.getUniqueId(), player.getName(), village, assignment);
    }

    private boolean startAssignment(Player feedback, UUID responsible, String actorName,
                                    Village village, BuilderAssignment assignment) {
        if (!active.hasQueue(assignment.siteId())) {
            statuses.put(assignment.workerId(), Status.PAUSIERT);
            return false;
        }
        boolean started = feedback == null
                ? active.startBuilderAutomatic(responsible, actorName, village, assignment.siteId())
                : active.startBuilder(feedback, village, assignment.siteId());
        if (!started) return false;
        runtime.put(assignment.siteId(), new RuntimeState());
        statuses.put(assignment.workerId(), Status.UNTERWEGS);
        return true;
    }

    void tick() {
        if (closing) return;
        for (BuilderAssignment assignment : List.copyOf(bySite.values())) {
            long siteId = assignment.siteId();
            if (!active.isBuilderActive(siteId)) {
                if (statuses.get(assignment.workerId()) == Status.BAUT
                        || statuses.get(assignment.workerId()) == Status.UNTERWEGS) {
                    stopAssignedPath(assignment);
                    runtime.remove(siteId);
                    statuses.put(assignment.workerId(), Status.PAUSIERT);
                }
                continue;
            }
            BuildSite site = site(siteId);
            Worker worker = site == null ? null : worker(site.villageId(), assignment.workerId());
            if (site == null || worker == null || worker.job() != Worker.Job.BUILDER) {
                active.pauseBuilder(siteId);
                statuses.put(assignment.workerId(), Status.BEWOHNER_FEHLT);
                notifyOnce(assignment, "Der Builder ist nicht mehr als Arbeiter registriert. Auftrag pausiert.");
                refreshAssignments();
                continue;
            }
            Villager villager = villager(worker);
            if (villager == null || villager.isDead()) {
                active.pauseBuilder(siteId);
                statuses.put(worker.id(), Status.BEWOHNER_FEHLT);
                notifyOnce(assignment, "Der Builder ist nicht geladen oder verstorben. Auftrag pausiert ohne Nachholbau.");
                continue;
            }
            if (!autoEnabled(worker.buildingId())) {
                stopAssignedPath(assignment);
                active.pauseBuilder(siteId);
                runtime.remove(siteId);
                statuses.put(worker.id(), Status.PAUSIERT);
                continue;
            }
            if (sleepDetector.test(villager)) {
                RuntimeState state = runtime.computeIfAbsent(siteId, ignored -> new RuntimeState());
                if (state.pathTarget != null) stopAssignedPath(assignment);
                state.pathStarted = 0;
                state.nextBlock = 0;
                state.lastPath = 0;
                state.pathTarget = null;
                state.stand = null;
                state.target = null;
                state.notified = false;
                statuses.put(worker.id(), Status.SCHLAEFT);
                continue;
            }
            BlockLink target = active.builderTarget(siteId);
            if (target == null) {
                if (active.progress(siteId).built() == active.progress(siteId).total()
                        && active.progress(siteId).total() > 0) completeAssignment(site, worker, villager, assignment);
                continue;
            }
            Location targetLocation = location(target);
            if (targetLocation == null) {
                active.pauseBuilder(siteId);
                statuses.put(worker.id(), Status.BEWOHNER_FEHLT);
                continue;
            }
            RuntimeState state = runtime.computeIfAbsent(siteId, ignored -> new RuntimeState());
            if (!target.equals(state.target)) {
                state.target = target;
                state.pathStarted = 0;
                state.lastPath = 0;
                state.nextBlock = 0;
            }
            if (intersectsTarget(villager, target)) {
                blockPath(siteId, worker.id(), assignment,
                        "Der Builder steht im nächsten Zielblock. Bitte freiräumen oder den Builder an seinen Bauposten rufen.");
                continue;
            }
            Location stand = builderPost(site, villager, state);
            if (stand == null) {
                blockPath(siteId, worker.id(), assignment,
                        "Kein sicherer Bauposten außerhalb des Gebäudes gefunden. Halte den Bodenbereich frei oder rufe den Builder erneut.");
                continue;
            }
            long now = targetLocation.getWorld().getGameTime();
            paths.target(villager, stand);
            if (!atStand(villager, stand) || !usableStand(centered(villager.getLocation()), target, site, state)) {
                if (state.pathStarted == 0) state.pathStarted = now;
                if (now - state.pathStarted >= config.get().builderPathTimeoutTicks()) {
                    blockPath(siteId, worker.id(), assignment, "Der Builder findet keinen Weg zu seinem Bauposten. Bitte freiräumen oder rufen.");
                    continue;
                }
                if (!followingOwnPath(villager, stand, state) && now - state.lastPath >= 20) {
                    boolean started = paths.moveTo(villager, stand);
                    state.pathTarget = started ? stand.clone() : null;
                    state.lastPath = now;
                }
                statuses.put(worker.id(), Status.UNTERWEGS);
                continue;
            }
            paths.arrived(villager);
            state.pathStarted = 0;
            state.lastPath = 0;
            state.pathTarget = null;
            if (state.nextBlock == 0) {
                state.nextBlock = now + config.get().builderIntervalTicks();
                statuses.put(worker.id(), Status.BAUT);
                continue;
            }
            if (now < state.nextBlock) {
                statuses.put(worker.id(), Status.BAUT);
                continue;
            }
            if (intersectsTarget(villager, target)
                    || !usableStand(centered(villager.getLocation()), target, site, state)) {
                blockPath(siteId, worker.id(), assignment,
                        "Der Builder steht im Zielblock oder an einem unsicheren Ort. Bitte freiräumen oder den Builder rufen.");
                continue;
            }
            ActiveConstructionService.BuilderStep step = active.builderStep(siteId, worker.villager());
            switch (step) {
                case BUILT -> {
                    villager.swingMainHand();
                    Block built = targetLocation.getBlock();
                    targetLocation.getWorld().playSound(targetLocation, built.getBlockData().getSoundGroup().getPlaceSound(), 0.6f, 1.0f);
                    state.nextBlock = now + config.get().builderIntervalTicks();
                    state.notified = false;
                    statuses.put(worker.id(), Status.BAUT);
                }
                case COMPLETE -> completeAssignment(site, worker, villager, assignment);
                case WAITING -> state.nextBlock = now + 5;
                case MATERIAL -> {
                    statuses.put(worker.id(), Status.MATERIAL_FEHLT);
                    notifyOnce(assignment, "Das gemeinsame Material reicht nicht aus. Builder-Auftrag pausiert.");
                }
                case BLOCKED -> {
                    statuses.put(worker.id(), Status.WEG_BLOCKIERT);
                    notifyOnce(assignment, "Die nächste Blockposition ist blockiert. Builder-Auftrag pausiert.");
                }
                case PAUSED -> statuses.put(worker.id(), Status.PAUSIERT);
            }
        }
    }

    void completeAssignment(BuildSite site, Worker worker, Villager villager, BuilderAssignment assignment) {
        Village village = villages.byId(site.villageId()).orElse(null);
        if (village == null) return;
        paths.stop(villager);
        Player feedback = Bukkit.getPlayer(assignment.assignedBy());
        active.completeBuilder(feedback, assignment.assignedBy(), worker.villager(), village, site.id(),
                () -> dispatchAutomatic(Bukkit.getPlayer(assignment.assignedBy()), assignment.assignedBy(), village, false));
        statuses.put(worker.id(), Status.FERTIG);
        runtime.remove(site.id());
        removeAssignment(site.id());
    }

    private void blockPath(long siteId, long workerId, BuilderAssignment assignment, String message) {
        stopAssignedPath(assignment);
        active.pauseBuilder(siteId);
        statuses.put(workerId, Status.WEG_BLOCKIERT);
        notifyOnce(assignment, message);
    }

    private Location location(BlockLink link) {
        World world = Bukkit.getWorld(link.world());
        return world == null ? null : new Location(world, link.x() + 0.5, link.y() + 0.5, link.z() + 0.5);
    }

    private Location builderPost(BuildSite site, Villager villager, RuntimeState state) {
        RuntimeState actual = state == null ? new RuntimeState() : state;
        if (actual.stand != null) return safePost(actual.stand, site) ? actual.stand : null;
        List<Location> candidates = new ArrayList<>();
        for (BlockLink post : active.outsidePostCandidates(site.id())) {
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                Location feet = location(post);
                if (feet == null) continue;
                feet.setY(feet.getY() + dy);
                if (safePost(feet, site)) candidates.add(feet);
            }
        }
        Location villagerLocation = villager.getLocation();
        candidates.sort(java.util.Comparator.comparingDouble((Location candidate) ->
                        candidate.getWorld().equals(villager.getWorld()) ? candidate.distanceSquared(villagerLocation) : Double.MAX_VALUE)
                .thenComparingDouble(Location::getX).thenComparingDouble(Location::getY).thenComparingDouble(Location::getZ));
        actual.stand = candidates.isEmpty() ? null : candidates.getFirst();
        if (actual.stand != null) {
            actual.reach = Math.max(config.get().builderWorkRadius(), active.horizontalReach(site.id(), actual.stand));
        }
        actual.pathStarted = 0;
        actual.lastPath = 0;
        actual.pathTarget = null;
        return actual.stand;
    }

    private boolean safePost(Location feet, BuildSite site) {
        return feet != null && feet.getWorld() != null
                && !active.isInsideFootprint(site.id(), feet.getBlockX(), feet.getBlockZ())
                && safeBody(feet);
    }

    private boolean usableStand(Location feet, BlockLink target, BuildSite site, RuntimeState state) {
        return withinWorkingArea(feet, target, site, state.reach)
                && !active.isInsideFootprint(site.id(), feet.getBlockX(), feet.getBlockZ())
                && !standIntersectsTarget(feet, target)
                && safeBody(feet);
    }

    private boolean safeBody(Location feet) {
        World world = feet.getWorld();
        if (!world.isChunkLoaded(feet.getBlockX() >> 4, feet.getBlockZ() >> 4)) return false;
        Block body = feet.getBlock();
        Block head = body.getRelative(0, 1, 0);
        Block ground = body.getRelative(0, -1, 0);
        return body.isPassable() && head.isPassable() && ground.getType().isSolid();
    }

    static boolean withinWorkingArea(Location feet, BlockLink target, BuildSite site, int horizontalRadius) {
        if (feet == null || feet.getWorld() == null || !feet.getWorld().getUID().equals(target.world())
                || Math.abs(feet.getBlockY() - site.location().y()) > 3) return false;
        double dx = feet.getX() - (target.x() + 0.5);
        double dz = feet.getZ() - (target.z() + 0.5);
        return dx * dx + dz * dz <= horizontalRadius * horizontalRadius;
    }

    private static org.bukkit.util.BoundingBox targetBounds(BlockLink target) {
        return new org.bukkit.util.BoundingBox(target.x(), target.y(), target.z(),
                target.x() + 1, target.y() + 1, target.z() + 1);
    }

    static boolean standIntersectsTarget(Location feet, BlockLink target) {
        org.bukkit.util.BoundingBox body = new org.bukkit.util.BoundingBox(
                feet.getX() - 0.35, feet.getY(), feet.getZ() - 0.35,
                feet.getX() + 0.35, feet.getY() + 1.95, feet.getZ() + 0.35);
        return body.overlaps(targetBounds(target));
    }

    private boolean intersectsTarget(Villager villager, BlockLink target) {
        return villager.getWorld().getUID().equals(target.world())
                && villager.getBoundingBox().clone().expand(0.05).overlaps(targetBounds(target));
    }

    private Location centered(Location location) {
        return new Location(location.getWorld(), location.getBlockX() + 0.5, location.getBlockY(),
                location.getBlockZ() + 0.5);
    }

    private boolean atStand(Villager villager, Location stand) {
        return villager.getWorld().equals(stand.getWorld()) && villager.getLocation().distanceSquared(stand) <= 4;
    }

    private boolean followingOwnPath(Villager villager, Location stand, RuntimeState state) {
        return state.pathTarget != null && paths.hasPath(villager)
                && state.pathTarget.getWorld().equals(stand.getWorld())
                && state.pathTarget.distanceSquared(stand) <= 4;
    }

    private String builderLabel(long villageId, Worker worker) {
        return residents.living(villageId).stream().filter(resident -> resident.villager().equals(worker.villager()))
                .findFirst().map(Resident::displayLabel).orElse("Builder (Worker-ID #" + worker.id() + ")");
    }

    private void stopAssignedPath(BuilderAssignment assignment) {
        BuildSite site = site(assignment.siteId());
        Worker worker = site == null ? null : worker(site.villageId(), assignment.workerId());
        Villager villager = worker == null ? null : villager(worker);
        if (villager != null) paths.stop(villager);
    }

    private void notifyOnce(BuilderAssignment assignment, String message) {
        RuntimeState state = runtime.computeIfAbsent(assignment.siteId(), ignored -> new RuntimeState());
        if (state.notified) return;
        state.notified = true;
        Player player = Bukkit.getPlayer(assignment.assignedBy());
        if (player != null) Msg.error(player, message);
        else Bukkit.getLogger().warning("[BlockLords] " + message);
    }

    private boolean canManage(Player player, Village village) {
        Role role = villages.role(village.id(), player.getUniqueId());
        if (role == Role.LANDHERR || role == Role.GEFOLGSMANN) return true;
        Msg.error(player, "Nur Landherr oder Gefolgsmann dürfen Builder verwalten.");
        return false;
    }

    private BuildSite site(long siteId) {
        for (Village village : villages.all()) {
            for (BuildSite site : construction.sites(village.id())) if (site.id() == siteId) return site;
        }
        return null;
    }

    private Worker worker(long villageId, long workerId) {
        return workers.workers(villageId).stream().filter(worker -> worker.id() == workerId).findFirst().orElse(null);
    }

    private Villager villager(Worker worker) {
        return Bukkit.getEntity(worker.villager()) instanceof Villager villager ? villager : null;
    }

    private void refreshAssignments() {
        tasks.database(assignmentRepository::all, this::replaceAssignments,
                error -> Bukkit.getLogger().warning("[BlockLords] Builder-Zuweisungen konnten nicht neu geladen werden: "
                        + error.getMessage()));
    }

    private void replaceAssignments(List<BuilderAssignment> assignments) {
        bySite.clear();
        byWorker.clear();
        for (BuilderAssignment assignment : assignments) putAssignment(assignment);
    }

    private void putAssignment(BuilderAssignment assignment) {
        bySite.put(assignment.siteId(), assignment);
        byWorker.put(assignment.workerId(), assignment);
    }

    private void removeAssignment(long siteId) {
        BuilderAssignment removed = bySite.remove(siteId);
        if (removed != null) byWorker.remove(removed.workerId());
    }

    private static final class RuntimeState {
        private long nextBlock;
        private long pathStarted;
        private long lastPath;
        private boolean notified;
        private BlockLink target;
        private Location stand;
        private Location pathTarget;
        private int reach;
    }
}
