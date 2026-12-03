package eu.praxios.blocklords.ui;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.BlueprintType;
import eu.praxios.blocklords.model.BuilderAssignment;
import eu.praxios.blocklords.model.BuildSite;
import eu.praxios.blocklords.model.Building;
import eu.praxios.blocklords.model.BuildingBed;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.QuestState;
import eu.praxios.blocklords.model.Resident;
import eu.praxios.blocklords.model.ResourceType;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.model.VillageStats;
import eu.praxios.blocklords.model.Worker;
import eu.praxios.blocklords.service.BuilderService;
import eu.praxios.blocklords.service.ConstructionService;
import eu.praxios.blocklords.service.FoundingService;
import eu.praxios.blocklords.service.ResearchService;
import eu.praxios.blocklords.service.ResidentService;
import eu.praxios.blocklords.service.PlacementModeService;
import eu.praxios.blocklords.service.StorageService;
import eu.praxios.blocklords.service.TaskRunner;
import eu.praxios.blocklords.service.VillageScanner;
import eu.praxios.blocklords.service.VillageService;
import eu.praxios.blocklords.service.WorkerService;
import eu.praxios.blocklords.util.Msg;
import eu.praxios.blocklords.util.VillageNames;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public final class UiService {
    private final Supplier<BlockLordsConfig> config;
    private final VillageService villages;
    private final FoundingService founding;
    private final VillageScanner scanner;
    private final TaskRunner tasks;
    private final BedrockUi bedrock;
    private final ConstructionService construction;
    private final StorageService storage;
    private final WorkerService workers;
    private final ResearchService research;
    private final ResidentService residents;
    private final PlacementModeService placement;
    private final MissionUiService missionUi;
    private final ImmigrationUiService immigrationUi;
    private final ProductionUiService productionUi;
    private final MemberUiService memberUi;
    private final eu.praxios.blocklords.service.ChatPreferenceService chatPreferences;
    private final eu.praxios.blocklords.service.PersonalPlotService personalPlots;
    private final eu.praxios.blocklords.service.ChunkBorderService borders;
    private eu.praxios.blocklords.service.BuilderService builders;

    public void setBuilderService(eu.praxios.blocklords.service.BuilderService builders) {
        this.builders = builders;
    }

    public UiService(Supplier<BlockLordsConfig> config, VillageService villages, FoundingService founding,
                     VillageScanner scanner, TaskRunner tasks, ConstructionService construction,
                     StorageService storage, WorkerService workers, ResearchService research,
                     ResidentService residents, PlacementModeService placement,
                     eu.praxios.blocklords.service.MissionService missions) {
        this(config, villages, founding, scanner, tasks, construction, storage, workers, research, residents, placement,
                missions, null, null, null);
    }

    public UiService(Supplier<BlockLordsConfig> config, VillageService villages, FoundingService founding,
                     VillageScanner scanner, TaskRunner tasks, ConstructionService construction,
                     StorageService storage, WorkerService workers, ResearchService research,
                     ResidentService residents, PlacementModeService placement,
                     eu.praxios.blocklords.service.MissionService missions,
                     eu.praxios.blocklords.service.ImmigrationService immigration,
                     eu.praxios.blocklords.service.ProductionService production) {
        this(config, villages, founding, scanner, tasks, construction, storage, workers, research, residents, placement,
                missions, immigration, production, null);
    }

    public UiService(Supplier<BlockLordsConfig> config, VillageService villages, FoundingService founding,
                     VillageScanner scanner, TaskRunner tasks, ConstructionService construction,
                     StorageService storage, WorkerService workers, ResearchService research,
                     ResidentService residents, PlacementModeService placement,
                     eu.praxios.blocklords.service.MissionService missions,
                     eu.praxios.blocklords.service.ImmigrationService immigration,
                     eu.praxios.blocklords.service.ProductionService production,
                     eu.praxios.blocklords.service.MemberService members) {
        this(config, villages, founding, scanner, tasks, construction, storage, workers, research, residents, placement,
                missions, immigration, production, members, null);
    }

    public UiService(Supplier<BlockLordsConfig> config, VillageService villages, FoundingService founding,
                     VillageScanner scanner, TaskRunner tasks, ConstructionService construction,
                     StorageService storage, WorkerService workers, ResearchService research,
                     ResidentService residents, PlacementModeService placement,
                     eu.praxios.blocklords.service.MissionService missions,
                     eu.praxios.blocklords.service.ImmigrationService immigration,
                     eu.praxios.blocklords.service.ProductionService production,
                     eu.praxios.blocklords.service.MemberService members,
                     eu.praxios.blocklords.service.ChatPreferenceService chatPreferences) {
        this(config, villages, founding, scanner, tasks, construction, storage, workers, research, residents, placement,
                missions, immigration, production, members, chatPreferences, null);
    }

    public UiService(Supplier<BlockLordsConfig> config, VillageService villages, FoundingService founding,
                     VillageScanner scanner, TaskRunner tasks, ConstructionService construction,
                     StorageService storage, WorkerService workers, ResearchService research,
                     ResidentService residents, PlacementModeService placement,
                     eu.praxios.blocklords.service.MissionService missions,
                     eu.praxios.blocklords.service.ImmigrationService immigration,
                     eu.praxios.blocklords.service.ProductionService production,
                     eu.praxios.blocklords.service.MemberService members,
                     eu.praxios.blocklords.service.ChatPreferenceService chatPreferences,
                     eu.praxios.blocklords.service.PersonalPlotService personalPlots) {
        this(config, villages, founding, scanner, tasks, construction, storage, workers, research, residents, placement,
                missions, immigration, production, members, chatPreferences, personalPlots, null);
    }

    public UiService(Supplier<BlockLordsConfig> config, VillageService villages, FoundingService founding,
                     VillageScanner scanner, TaskRunner tasks, ConstructionService construction,
                     StorageService storage, WorkerService workers, ResearchService research,
                     ResidentService residents, PlacementModeService placement,
                     eu.praxios.blocklords.service.MissionService missions,
                     eu.praxios.blocklords.service.ImmigrationService immigration,
                     eu.praxios.blocklords.service.ProductionService production,
                     eu.praxios.blocklords.service.MemberService members,
                     eu.praxios.blocklords.service.ChatPreferenceService chatPreferences,
                     eu.praxios.blocklords.service.PersonalPlotService personalPlots,
                     eu.praxios.blocklords.service.ChunkBorderService borders) {
        this.config = config;
        this.villages = villages;
        this.founding = founding;
        this.scanner = scanner;
        this.tasks = tasks;
        this.construction = construction;
        this.storage = storage;
        this.workers = workers;
        this.research = research;
        this.residents = residents;
        this.placement = placement;
        this.chatPreferences = chatPreferences;
        this.personalPlots = personalPlots;
        this.borders = borders;
        BedrockUi candidate = null;
        if (Bukkit.getPluginManager().isPluginEnabled("Floodgate") && config.get().bedrockForms()) {
            try {
                Class.forName("org.geysermc.floodgate.api.FloodgateApi", false, getClass().getClassLoader());
                Class.forName("org.geysermc.cumulus.form.Form", false, getClass().getClassLoader());
                candidate = new BedrockUi(tasks);
            } catch (ClassNotFoundException | NoClassDefFoundError unavailable) {
                Bukkit.getLogger().warning("BlockLords: Floodgate erkannt, aber Formular-API nicht verfügbar; Java/Befehle bleiben aktiv.");
            }
        }
        this.bedrock = candidate;
        this.missionUi = new MissionUiService(missions, this);
        this.immigrationUi = new ImmigrationUiService(immigration, this);
        this.productionUi = new ProductionUiService(production, storage, this);
        this.memberUi = new MemberUiService(members, villages, this);
    }

    public void openBell(Player player, Block bell) {
        villages.atBell(bell).ifPresentOrElse(village -> {
            if (village.owner().equals(player.getUniqueId())) {
                villages.markActivity(village, player.getUniqueId());
            }
            openVillage(player, village);
        }, () -> openUnclaimed(player, bell));
    }

    public void openTargetInfo(Player player) {
        Block target = player.getTargetBlockExact(6);
        if (target != null && target.getType() == Material.BELL) {
            openBell(player, target);
            return;
        }
        villages.at(player.getLocation()).ifPresentOrElse(village -> openVillage(player, village),
                () -> Msg.error(player, "Visiere eine Dorfglocke an oder betritt ein BlockLords-Dorf."));
    }

    public void openUnclaimed(Player player, Block bell) {
        ClaimRegion region = new ClaimRegion(bell.getWorld().getUID(), bell.getX(), bell.getY(), bell.getZ(), 1);
        if (bedrockAvailable(player)) {
            bedrock.openUnclaimed(player, bell, founding.questInfo(player),
                    () -> founding.startQuest(player, bell), () -> openFoundNames(player, bell));
            return;
        }
        MenuHolder holder = new MenuHolder(MenuContext.unclaimed(region));
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("BlockLords · Dorf entdecken"));
        holder.inventory(inventory);
        inventory.setItem(11, item(Material.BOOK, "Unbeanspruchte Dorfglocke",
                "Position: " + bell.getX() + "/" + bell.getY() + "/" + bell.getZ(), founding.questInfo(player)));
        inventory.setItem(13, item(Material.OAK_SAPLING, "Gründungsquest starten",
                "Erkunde Bett, Nahrung und Arbeitsplatz.", "Die erste Gründung ist anschließend kostenlos."));
        inventory.setItem(15, item(Material.EMERALD, "Dorf gründen",
                founding.quest(player).founderCompleted() ? "Dorfnamen wählen" : "Erst Gründungsquest abschließen"));
        inventory.setItem(22, item(Material.BARRIER, "Schließen"));
        player.openInventory(inventory);
    }

    public void openFoundNames(Player player, Block bell) {
        QuestState state = founding.quest(player);
        if (config.get().requireQuest() && !state.founderCompleted()) {
            Msg.error(player, "Schließe zuerst die Gründungsquest ab: " + founding.questInfo(player));
            return;
        }
        List<String> names = VillageNames.suggestions();
        if (bedrockAvailable(player)) {
            bedrock.openFoundName(player, names.getFirst(), name -> founding.found(player, bell, name,
                    village -> openVillage(player, village)));
            return;
        }
        ClaimRegion region = new ClaimRegion(bell.getWorld().getUID(), bell.getX(), bell.getY(), bell.getZ(), 1);
        MenuHolder holder = new MenuHolder(MenuContext.foundNames(region, names));
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("BlockLords · Dorfname wählen"));
        holder.inventory(inventory);
        int[] slots = {11, 13, 15};
        for (int index = 0; index < names.size(); index++) {
            inventory.setItem(slots[index], item(Material.EMERALD, "Als '" + names.get(index) + "' gründen",
                    "Kosten: " + (villages.owned(player.getUniqueId()).isEmpty() ? "kostenlos" : config.get().nextVillageCost() + " Smaragde")));
        }
        inventory.setItem(18, item(Material.BARRIER, "Zurück"));
        inventory.setItem(22, item(Material.WRITABLE_BOOK, "Eigener Name per Befehl", "/bl found <Dorfname>"));
        player.openInventory(inventory);
    }

    public void openVillage(Player player, Village village) {
        String content = "Landherr: " + ownerName(village) + " · Mitglieder: " + villages.memberCount(village.id())
                + "\nLevel " + village.level() + " · XP " + village.xp() + " · " + village.status()
                + "\n" + statsText(village);
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        actions.add(UiAction.of(Material.CHEST, "Dorfvorrat", () -> openStorage(player, village), storage.summary(village.id())));
        actions.add(UiAction.of(Material.OAK_PLANKS, "Bauen & Baustellen", () -> placement.openRoot(player, village),
                "Hotbar-Menü: Bauen, Baustellen, Bewohner und Vorschau."));
        actions.add(UiAction.of(Material.WRITABLE_BOOK, "Missionen", () -> openMissions(player, village),
                "Zwei persönliche Angebote und eine Dorfmission · kein Verfall."));
        actions.add(UiAction.of(Material.VILLAGER_SPAWN_EGG, "Bewohner", () -> openWorkers(player, village)));
        actions.add(UiAction.of(Material.POPPY, "Einwanderung", () -> openImmigration(player, village),
                "Wanderer, Voraussetzungen und Aufnahme ab Level 2."));
        actions.add(UiAction.of(Material.OAK_DOOR, "Gebäude", () -> openBuildings(player, village),
                "Arbeitsplätze, Schlafplätze und zugewiesene Bewohner."));
        actions.add(UiAction.of(Material.ENCHANTED_BOOK, "Bibliothek & Forschung", () -> openResearch(player, village),
                construction.buildings(village.id()).stream().anyMatch(building -> building.type() == BlueprintType.BIBLIOTHEK)
                        ? "Forschung der vorhandenen Bibliothek · auch über deren Kiste erreichbar."
                        : "Gesperrt: Baue zuerst eine Bibliothek."));
        actions.add(UiAction.of(Material.BOOK, "Dorf Infos", () -> openVillageInfo(player, village), levelLore(village)));
        actions.add(UiAction.of(Material.PLAYER_HEAD, "Mitglieder", () -> openMembers(player, village),
                "Rollen, Einladungen, Austritt und Entfernung."));
        actions.add(UiAction.of(Material.NAME_TAG, "Chat-Dorf", () -> openChatPreferences(player),
                "Festes Dorf und Rolle für den Chat-Prefix; kein Wechsel durch Bewegung."));
        actions.add(UiAction.of(Material.OAK_DOOR, "Parzellen", () -> openPersonalPlots(player, village),
                "Private Chunks, Zuweisung und Abholfristen."));
        actions.add(UiAction.of(Material.COMPASS, "Dorfmenü-Kompass", () -> Bukkit.dispatchCommand(player, "bl menu"),
                "Gibt dir den Kompass zum Öffnen des Dorfmenüs ins Inventar."));
        actions.add(UiAction.of(Material.BARRIER, "Schließen", player::closeInventory));
        openActions(player, "BlockLords · " + village.name(), content, actions);
    }

    public void openMissions(Player player, Village village) {
        missionUi.open(player, village);
    }

    public void openImmigration(Player player, Village village) {
        immigrationUi.open(player, village);
    }

    public void openProduction(Player player, Village village) {
        productionUi.open(player, village);
    }

    public void openProduction(Player player, Village village, Runnable back) {
        productionUi.open(player, village, back);
    }

    public void openMembers(Player player, Village village) {
        memberUi.open(player, village);
    }

    public void openInvitations(Player player) {
        memberUi.openInvitations(player);
    }

    public void openChatPreferences(Player player) {
        new ChatUiService(chatPreferences, this).open(player);
    }

    public void openPersonalPlots(Player player, Village village) {
        new PersonalPlotUiService(personalPlots, villages, this).open(player, village);
    }

    public void openVillageInfo(Player player, Village village) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        actions.add(UiAction.of(Material.PAPER, "Dorfname", () -> { }, village.name()));
        actions.add(UiAction.of(Material.PLAYER_HEAD, "Landherr", () -> { }, ownerName(village)));
        actions.add(UiAction.of(Material.EXPERIENCE_BOTTLE, "Dorf-Level " + village.level(), () -> { }, levelLore(village)));
        long assigned = workers.workers(village.id()).size();
        int freeJobs = construction.buildings(village.id()).stream().filter(building -> building.type().workplace())
                .mapToInt(building -> (int) Math.max(0, workers.capacity() - workers.workers(village.id()).stream()
                        .filter(worker -> worker.buildingId() == building.id()).count())).sum();
        actions.add(UiAction.of(Material.ANVIL, "Arbeiter · " + assigned, () -> { }, freeJobs + " freie Arbeitsplätze."));
        actions.add(UiAction.of(Material.VILLAGER_SPAWN_EGG, "Bewohner · " + residents.living(village.id()).size(),
                () -> openWorkers(player, village), residents.confirmed(village.id()) + " bestätigt · "
                + residents.unconfirmed(village.id()) + " unbestätigt"));
        long homeless = residents.living(village.id()).stream().filter(resident -> !resident.hasBed()).count();
        if (scanner.fresh(village).isEmpty()) {
            scanner.request(village, stats -> {
                if (net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                        .serialize(player.getOpenInventory().title()).startsWith("Dorf Infos · ")) {
                    openVillageInfo(player, village);
                }
            });
        }
        long beds = scanner.fresh(village).map(stats -> (long) stats.beds()).orElse(-1L);
        String bedText = beds < 0 ? "Vermessung läuft …" : beds + " Betten";
        actions.add(UiAction.of(Material.RED_BED, "Betten & Obdachlose", () -> { },
                bedText + " · " + homeless + " Bewohner ohne Bett"));
        actions.add(UiAction.of(Material.CHEST, "Dorfvorrat", () -> openStorage(player, village), storage.summary(village.id())));
        for (BlueprintType type : BlueprintType.values()) {
            actions.add(UiAction.of(Material.OAK_PLANKS, type.displayName() + " · +" + type.xp() + " Dorf-XP",
                    () -> { }, "Erstmaliger Bauabschluss"));
        }
        String borderLabel = borders != null && borders.enabledFor(player) ? "Dorfgrenze ausblenden" : "Dorfgrenze anzeigen";
        actions.add(UiAction.of(Material.REDSTONE, borderLabel, () -> {
            if (borders != null) {
                borders.toggle(player);
                openVillageInfo(player, village);
            }
        }, "Rote Vollwand im Nahbereich · persönlich ein-/ausblenden", "Alternative: /bl border"));
        actions.add(UiAction.of(Material.MAP, "Dorf vermessen", () -> scanner.requestAndNotify(village, player)));
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openVillage(player, village)));
        openActions(player, "Dorf Infos · " + village.name(), "Dorfdaten und XP für erstmalige Bauabschlüsse.", actions);
    }

    public void openStorage(Player player, Village village) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        actions.add(UiAction.of(Material.HOPPER, "Alles einlagern", () -> {
            storage.depositAll(player, village);
            refreshStorageView(player, village);
        }, "Nimmt nur eindeutig zugeordnete Ressourcen aus deinem Inventar."));
        for (ResourceType resource : ResourceType.values()) {
            int balance = storage.balances(village.id()).getOrDefault(resource, 0);
            actions.add(UiAction.of(resource.canonicalItem(), resource.displayName() + " · Bestand: " + balance,
                    () -> {
                        storage.deposit(player, village, resource, 64);
                        refreshStorageView(player, village);
                    }, () -> {
                        storage.withdraw(player, village, resource, 64);
                        refreshStorageView(player, village);
                    }, "Links: 64 einlagern · Rechts: 64 entnehmen",
                    "Eigene Items normal bearbeiten",
                    "Shift+Links: Stack · Shift+Rechts: 1 einlagern"));
        }
        actions.add(UiAction.of(Material.ANVIL, "Produktion",
                () -> openProduction(player, village, () -> openStorage(player, village)),
                "Ertrag, Verbrauch und Pausen pro Ressource."));
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openVillage(player, village)));
        openActions(player, "Vorrat · " + village.name(), storage.summary(village.id()), actions, "STORAGE");
    }

    public void openBuildings(Player player, Village village) {
        openBuildingsPage(player, village, 0);
    }

    private void openBuildingsPage(Player player, Village village, int page) {
        List<Building> buildings = construction.buildings(village.id()).stream()
                .sorted(java.util.Comparator.comparingLong(Building::id)).toList();
        int pageSize = 36;
        int safePage = Math.max(0, Math.min(page, Math.max(0, (buildings.size() - 1) / pageSize)));
        int start = safePage * pageSize;
        int end = Math.min(buildings.size(), start + pageSize);
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        for (Building building : buildings.subList(start, end)) {
            List<String> lore = buildingLore(village, building);
            Material icon = building.type().workplace() ? Material.ANVIL
                    : construction.beds(building).isEmpty() ? Material.OAK_PLANKS : Material.RED_BED;
            actions.add(UiAction.of(icon, "#" + building.id() + " " + building.type().displayName(),
                    () -> openBuildingInfo(player, village, building, () -> openBuildingsPage(player, village, safePage)),
                    lore.toArray(new String[0])));
        }
        if (buildings.isEmpty()) {
            actions.add(UiAction.of(Material.BOOK, "Noch keine fertigen Gebäude", () -> { }));
        }
        if (safePage > 0) {
            actions.add(UiAction.of(Material.ARROW, "Vorherige Seite",
                    () -> openBuildingsPage(player, village, safePage - 1)));
        }
        if (end < buildings.size()) {
            actions.add(UiAction.of(Material.ARROW, "Nächste Seite",
                    () -> openBuildingsPage(player, village, safePage + 1)));
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openVillage(player, village)));
        int pages = Math.max(1, (buildings.size() + pageSize - 1) / pageSize);
        openActions(player, "Gebäude · " + village.name() + " · " + (safePage + 1) + "/" + pages,
                "Belegung zeigt Zuweisungen und reale Betten, nicht die aktuelle Position der Villager.", actions);
    }

    private List<String> buildingLore(Village village, Building building) {
        List<String> lore = new java.util.ArrayList<>();
        if (building.type().workplace()) {
            List<Worker> assigned = workers.workers(village.id()).stream()
                    .filter(worker -> worker.buildingId() == building.id())
                    .sorted(java.util.Comparator.comparingLong(Worker::id)).toList();
            int free = Math.max(0, workers.capacity() - assigned.size());
            lore.add("Arbeitsplätze: " + assigned.size() + "/" + workers.capacity() + " belegt · " + free + " frei");
            if (assigned.isEmpty()) lore.add("Kein Arbeiter zugewiesen.");
            for (Worker worker : assigned) {
                Resident resident = residents.living(village.id()).stream()
                        .filter(candidate -> candidate.villager().equals(worker.villager())).findFirst().orElse(null);
                lore.add(resident == null ? "Arbeiter #" + worker.id() + " · nicht mehr registriert"
                        : "Arbeiter: " + resident.displayLabel());
            }
        }
        List<BuildingBed> beds = construction.beds(building);
        if (!beds.isEmpty()) {
            int free = 0;
            int damaged = 0;
            boolean fullyLoaded = true;
            List<String> occupants = new java.util.ArrayList<>();
            for (BuildingBed bed : beds) {
                Resident occupant = bedOccupant(village, bed);
                org.bukkit.World world = Bukkit.getWorld(bed.foot().world());
                if (world == null || !world.isChunkLoaded(bed.foot().x() >> 4, bed.foot().z() >> 4)
                        || !world.isChunkLoaded(bed.head().x() >> 4, bed.head().z() >> 4)) {
                    fullyLoaded = false;
                    continue;
                }
                var footData = world.getBlockAt(bed.foot().x(), bed.foot().y(), bed.foot().z()).getBlockData();
                var headData = world.getBlockAt(bed.head().x(), bed.head().y(), bed.head().z()).getBlockData();
                boolean present = footData instanceof org.bukkit.block.data.type.Bed foot
                        && foot.getPart() == org.bukkit.block.data.type.Bed.Part.FOOT
                        && headData instanceof org.bukkit.block.data.type.Bed head
                        && head.getPart() == org.bukkit.block.data.type.Bed.Part.HEAD;
                if (!present) {
                    damaged++;
                    if (occupant != null) occupants.add(occupant.displayLabel() + " · Bett beschädigt");
                } else if (occupant == null) {
                    free++;
                } else {
                    occupants.add(occupant.displayLabel());
                }
            }
            if (!fullyLoaded) lore.add("Schlafplätze: Prüfung benötigt geladene Chunks.");
            else lore.add("Schlafplätze: " + free + "/" + beds.size() + " frei"
                    + (damaged == 0 ? "" : " · " + damaged + " beschädigt"));
            occupants.forEach(name -> lore.add("Bett: " + name));
        }
        if (lore.isEmpty()) lore.add("Kein Arbeits- oder Schlafplatz.");
        return lore;
    }

    private Resident bedOccupant(Village village, BuildingBed bed) {
        return residents.living(village.id()).stream().filter(resident -> resident.bed() != null
                && (resident.bed().equals(bed.foot()) || resident.bed().equals(bed.head()))).findFirst().orElse(null);
    }

    public void openBuild(Player player, Village village) {
        openBuildPage(player, village, 0);
    }

    public void openBuildPage(Player player, Village village, int page) {
        List<BlueprintType> types = java.util.Arrays.asList(BlueprintType.values());
        int pageSize = 8;
        int safePage = Math.max(0, Math.min(page, Math.max(0, (types.size() - 1) / pageSize)));
        int start = safePage * pageSize;
        int end = Math.min(types.size(), start + pageSize);
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        for (BlueprintType type : types.subList(start, end)) {
            actions.add(UiAction.of(Material.OAK_PLANKS, type.displayName() + " · Vorschau",
                    () -> {
                        player.closeInventory();
                        if (construction.previewInFront(player, village, type)) {
                            placement.enterExisting(player);
                        }
                    }, type.requiredLevel() > village.level()
                            ? "Gesperrt: benötigt Level " + type.requiredLevel() + " · aktuell " + village.level()
                            : "Kosten: " + type.cost()));
        }
        if (safePage > 0) {
            actions.add(UiAction.of(Material.ARROW, "Zurück · Seite " + safePage,
                    () -> openBuildPage(player, village, safePage - 1)));
        }
        if (end < types.size()) {
            actions.add(UiAction.of(Material.ARROW, "Weiter · Seite " + (safePage + 2),
                    () -> openBuildPage(player, village, safePage + 1)));
        }
        if (construction.hasPreview(player)) {
            actions.add(UiAction.of(Material.REPEATER, "Hotbar-Werkzeugmodus", () -> placement.enterExisting(player),
                    "Sicheres Inventar-Snapshot und Wiederherstellung."));
            actions.add(UiAction.of(Material.COMPASS, "Platzierungssteuerung", () -> openPlacementControls(player)));
        }
        actions.add(UiAction.of(Material.CRAFTING_TABLE, "Meine Baustellen", () -> openSites(player, village)));
        actions.add(UiAction.glowing(Material.STICK, "Bauhammer-Rezept", () -> openHammerRecipe(player, village),
                "2 Holzbretter + 1 Bruchstein + 2 Stöcke", "Direktklick auf die Baustelle wählt und baut."));
        actions.add(UiAction.of(Material.BARRIER, "Verlassen", player::closeInventory));
        openActions(player, "Bauen · " + village.name() + " · " + (safePage + 1) + "/"
                + Math.max(1, (types.size() + pageSize - 1) / pageSize),
                "Acht Bauoptionen pro Seite. Wähle eine Vorschau oder öffne deine Baustellen.", actions);
    }

    public void openSites(Player player, Village village) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        for (BuildSite site : construction.sites(village.id())) {
            var progress = construction.constructionProgress(site.id());
            actions.add(UiAction.of(Material.CRAFTING_TABLE, "#" + site.id() + " " + site.type().displayName(),
                    () -> openSite(player, village, site), "Status: " + site.status(),
                    construction.hasActiveQueue(site.id()) ? "Verbaut: " + progress.built() + "/" + progress.total()
                            : "Rest: " + remaining(site)));
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openBuild(player, village)));
        openActions(player, "Baustellen · " + village.name(), construction.sites(village.id()).isEmpty()
                ? "Noch keine Baustellen." : "Beiträge mehrerer Spieler werden protokolliert.", actions);
    }

    public void openHammerRecipe(Player player, Village village) {
        openHammerRecipe(player, village, null);
    }

    public void openHammerRecipe(Player player, Village village, BuildSite returnSite) {
        Runnable back = returnSite == null ? () -> openBuild(player, village) : () -> openSite(player, village, returnSite);
        if (construction.hammerRecipe() != null) construction.hammerRecipe().discover(player);
        if (bedrockAvailable(player)) {
            java.util.List<UiAction> compact = new java.util.ArrayList<>();
            compact.add(UiAction.of(Material.OAK_PLANKS, "Oben: Holzbretter – Bruchstein – Holzbretter", () -> { }));
            compact.add(UiAction.of(Material.STICK, "Mitte und unten mittig: je 1 Stock", () -> { }));
            compact.add(UiAction.glowing(Material.STICK, "Universeller Bauhammer", () -> { },
                    "Rechtsklick auf eine Baustelle: auswählen und bauen.", "Sneak+Rechtsklick · Builder: pausieren/fortsetzen."));
            compact.add(UiAction.of(Material.ARROW, "Zurück", back));
            openActions(player, "Bauhammer · Rezept",
                    "2 Holzbretter + 1 Bruchstein + 2 Stöcke. Das Rezept wurde freigeschaltet.", compact);
            return;
        }
        UiAction empty = UiAction.of(Material.LIGHT_GRAY_STAINED_GLASS_PANE, " ", () -> { });
        java.util.List<UiAction> grid = new java.util.ArrayList<>(java.util.Collections.nCopies(45, empty));
        grid.set(10, UiAction.of(Material.OAK_PLANKS, "Holzbretter", () -> { }, "Obere Reihe · Links"));
        grid.set(11, UiAction.of(Material.COBBLESTONE, "Bruchstein", () -> { }, "Obere Reihe · Mitte"));
        grid.set(12, UiAction.of(Material.OAK_PLANKS, "Holzbretter", () -> { }, "Obere Reihe · Rechts"));
        grid.set(20, UiAction.of(Material.STICK, "Stock", () -> { }, "Mittlere Reihe · Mitte"));
        grid.set(29, UiAction.of(Material.STICK, "Stock", () -> { }, "Untere Reihe · Mitte"));
        grid.set(24, UiAction.glowing(Material.STICK, "Universeller Bauhammer", () -> { },
                "Rechtsklick: Baustelle direkt oder eindeutig bis 8 Blöcke fokussieren.",
                "Sneak+Rechtsklick · Builder: Bauprozess pausieren oder fortsetzen.",
                "Builder respektieren weiterhin den Bauhütten-Auto-Schalter."));
        grid.set(40, UiAction.of(Material.ARROW, "Zurück", back));
        openActions(player, "Bauhammer · Rezept", "2 Holzbretter + 1 Bruchstein + 2 Stöcke", grid);
    }

    public void openPlacementControls(Player player) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        actions.add(UiAction.of(Material.OAK_SIGN, "Position neu setzen", () -> construction.movePreview(player)));
        actions.add(UiAction.of(Material.REDSTONE_TORCH, "Links rotieren", () -> construction.rotatePreview(player, -90)));
        actions.add(UiAction.of(Material.REPEATER, "Rechts rotieren", () -> construction.rotatePreview(player, 90)));
        actions.add(UiAction.of(Material.EMERALD, "Baustelle bestätigen", () -> construction.confirmPreview(player)));
        actions.add(UiAction.of(Material.BARRIER, "Vorschau abbrechen", () -> construction.cancelPreview(player)));
        openActions(player, "Platzierung", "Alle Aktionen sind auch als Hotbar-Werkzeuge über /bl build tools verfügbar.", actions);
    }

    public void openSite(Player player, Village village, BuildSite site) {
        construction.selectSite(player, site);
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        if (!construction.hasActiveQueue(site.id())) {
            actions.add(UiAction.of(Material.CHEST, "Inventar beisteuern", () -> construction.contribute(player, village)));
            actions.add(UiAction.of(Material.ENDER_CHEST, "Dorfvorrat verwenden", () -> construction.fund(player, village)));
        }
        if (construction.hasActiveQueue(site.id())) {
            BuilderAssignment assignedBuilder = builders == null ? null : builders.assignmentForSite(site.id()).orElse(null);
            if (construction.isConstructionPaused(site.id())) {
                actions.add(UiAction.of(Material.OAK_SIGN, "Anleitung anzeigen", () -> construction.start(player, village),
                        "Geführte Hilfe · freie Auto-Builder können übernehmen."));
            } else {
                actions.add(UiAction.of(Material.PAPER, "Pause", () -> construction.pause(player, village)));
            }
            actions.add(UiAction.glowing(Material.STICK, "Bauhammer-Rezept", () -> openHammerRecipe(player, village, site),
                    "2 Holzbretter + 1 Bruchstein + 2 Stöcke", "Direktklick auf die Baustelle wählt und baut."));
            if (builders != null) {
                if (assignedBuilder == null) {
                    actions.add(UiAction.of(Material.VILLAGER_SPAWN_EGG, "Builder zuweisen",
                            () -> openBuilderAssign(player, village, site), "Ein Builder · ein Auftrag · dieselbe Kiste."));
                } else {
                    Worker worker = workers.workers(village.id()).stream()
                            .filter(candidate -> candidate.id() == assignedBuilder.workerId()).findFirst().orElse(null);
                    Resident resident = worker == null ? null : residents.living(village.id()).stream()
                            .filter(candidate -> candidate.villager().equals(worker.villager())).findFirst().orElse(null);
                    String name = resident == null ? "Arbeiter #" + assignedBuilder.workerId() : resident.displayLabel();
                    actions.add(UiAction.of(Material.NAME_TAG, "Builder: " + name, () -> { },
                            "Status: " + builders.statusLabel(assignedBuilder.workerId()),
                            worker == null ? "Bauhütte nicht gefunden" : "Bauhütte #" + worker.buildingId()));
                    if (builders.status(assignedBuilder.workerId()) == BuilderService.Status.WEG_BLOCKIERT) {
                        actions.add(UiAction.of(Material.ENDER_PEARL, "Builder rufen",
                                () -> builders.callBuilder(player, village, site.id()), "Sicheren Arbeitsplatz erneut ansteuern."));
                    }
                    actions.add(UiAction.of(Material.BARRIER, "Builder lösen",
                            () -> builders.unassign(player, village, site.id(), () -> openSite(player, village, site)),
                            "Auftrag lösen · Arbeitsplatz in der Bauhütte bleibt."));
                }
            }
        } else {
            actions.add(UiAction.of(Material.OAK_SIGN, "Anleitung starten", () -> construction.start(player, village),
                    site.complete() ? "Hologramme/Hammer · freie Auto-Builder werden zugewiesen." : "Rest: " + remaining(site)));
        }
        actions.add(UiAction.of(Material.BARRIER, "Baustelle abbrechen", () -> {
            player.closeInventory();
            construction.cancelSite(player, village, site.id());
        }, "Restmaterial zurück · bereits gesetzte Blöcke bleiben stehen."));
        actions.add(UiAction.of(Material.ARROW, "Schließen", player::closeInventory));
        int required = site.required().values().stream().mapToInt(Integer::intValue).sum();
        int supplied = site.contributed().values().stream().mapToInt(Integer::intValue).sum();
        var progress = construction.constructionProgress(site.id());
        String activeLayer = progress.activeY() == null ? "" : " · Ebene " + progress.activeY();
        openActions(player, "Baustelle #" + site.id(), site.type().displayName()
                + "\nMaterial: " + supplied + "/" + required + " · Verbaut: " + progress.built() + "/" + progress.total()
                + activeLayer + "\nRest: " + remaining(site), actions);
    }

    public void openBuilderAssign(Player player, Village village, BuildSite site) {
        if (builders == null) {
            Msg.error(player, "Der Builder-Dienst ist nicht verfügbar.");
            return;
        }
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        for (Worker worker : workers.workers(village.id())) {
            if (worker.job() != Worker.Job.BUILDER || builders.assignmentForWorker(worker.id()).isPresent()) continue;
            Resident resident = residents.living(village.id()).stream()
                    .filter(candidate -> candidate.villager().equals(worker.villager())).findFirst().orElse(null);
            if (resident == null) continue;
            actions.add(UiAction.of(Material.NAME_TAG, resident.displayLabel(),
                    () -> builders.assign(player, village, site.id(), worker.id(), () -> openSite(player, village, site)),
                    "Arbeiter-ID " + worker.id() + " · Bauhütte #" + worker.buildingId(),
                    "Status: " + builders.status(worker.id())));
        }
        if (actions.isEmpty()) {
            actions.add(UiAction.of(Material.BOOK, "Kein freier Builder", () -> { },
                    "Zuerst einen Bewohner in einer Bauhütte als Builder zuweisen."));
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openSite(player, village, site)));
        openActions(player, "Builder für Baustelle #" + site.id(), "Ein Builder kann nur einen Auftrag gleichzeitig bearbeiten.", actions);
    }

    public void openWorkers(Player player, Village village) {
        openWorkersPage(player, village, 0);
    }

    private void openWorkersPage(Player player, Village village, int page) {
        List<Resident> living = residents.living(village.id()).stream()
                .sorted(java.util.Comparator.comparingInt(Resident::number)).toList();
        java.util.Map<UUID, Worker> assigned = new java.util.HashMap<>();
        workers.workers(village.id()).forEach(worker -> assigned.put(worker.villager(), worker));
        int pageSize = 36;
        int safePage = Math.max(0, Math.min(page, Math.max(0, (living.size() - 1) / pageSize)));
        int start = safePage * pageSize;
        int end = Math.min(living.size(), start + pageSize);
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        actions.add(UiAction.of(Material.BOOK, "Wie wird ein Bewohner Arbeiter?", () -> { },
                "Registrierten freien Bewohner im Detail selbst zuweisen.",
                "Voraussetzung: fertige Farm, Mine oder Bauhütte. Farm = Bauernhaus + Feld.",
                "Nahrung ermöglicht Produktion; ein Bett versorgt den Wohnraum."));
        for (Resident resident : living.subList(start, end)) {
            List<String> lore = new java.util.ArrayList<>();
            lore.add(resident.hasBed() ? "Bett: vorhanden" : "Bett: fehlt");
            Worker worker = assigned.get(resident.villager());
            if (worker == null) {
                lore.add("Arbeitslos");
            } else {
                lore.add("Beruf: " + jobLabel(worker.job()) + " · Gebäude #" + worker.buildingId());
                if (worker.job() == Worker.Job.BUILDER && builders != null) {
                    builders.assignmentForWorker(worker.id()).ifPresentOrElse(
                            assignment -> lore.add("Auftrag: Baustelle #" + assignment.siteId()),
                            () -> lore.add("Kein Baustellenauftrag"));
                    lore.add("Status: " + builders.statusLabel(worker.id()));
                }
            }
            actions.add(UiAction.of(Material.NAME_TAG, resident.displayLabel(),
                    () -> openResident(player, village, resident), lore.toArray(new String[0])));
        }
        if (!residents.dead(village.id()).isEmpty()) {
            actions.add(UiAction.of(Material.SKELETON_SKULL, "Verlorene · " + residents.dead(village.id()).size(),
                    () -> openDeadResidents(player, village), "Verlorene Bewohner anzeigen und entfernen."));
        }
        if (safePage > 0) {
            actions.add(UiAction.of(Material.ARROW, "Vorherige Seite",
                    () -> openWorkersPage(player, village, safePage - 1)));
        }
        if (end < living.size()) {
            actions.add(UiAction.of(Material.ARROW, "Nächste Seite",
                    () -> openWorkersPage(player, village, safePage + 1)));
        }
        actions.add(UiAction.of(Material.BELL, "Versammlung läuten", () -> residents.assemble(player, village),
                "Bestätigt Anwesende und meldet neue sowie bettlose Bewohner."));
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openVillage(player, village)));
        String content = "Register: " + living.size() + " lebende Bewohner · "
                + residents.confirmed(village.id()) + " bestätigt · " + residents.unconfirmed(village.id()) + " unbestätigt · "
                + residents.free(village.id(), workers.workers(village.id())).size() + " frei · "
                + residents.dead(village.id()).size() + " verloren.\n"
                + "Sneak + Rechtsklick auf die Dorfglocke startet ebenfalls die Versammlung.";
        openActions(player, "Bewohner · " + village.name() + " · " + (safePage + 1) + "/"
                + Math.max(1, (living.size() + pageSize - 1) / pageSize), content, actions);
    }

    private String jobLabel(Worker.Job job) {
        return switch (job) {
            case FARMER -> "Bauer";
            case MINER -> "Minenarbeiter";
            case BUILDER -> "Builder";
            default -> job.name();
        };
    }

    public void openDeadResidents(Player player, Village village) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        residents.dead(village.id()).forEach(resident -> actions.add(UiAction.of(Material.SKELETON_SKULL,
                resident.displayLabel(), () -> { }, "Verloren · Namen und Nummer bleiben bis zum Aufräumen erhalten.")));
        if (!residents.dead(village.id()).isEmpty()) {
            actions.add(UiAction.of(Material.BARRIER, "Verlorene entfernen", () -> {
                player.closeInventory();
                residents.purgeDead(player, village);
            }, "Entfernt alle verlorenen Einträge aus diesem Dorfregister."));
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openWorkers(player, village)));
        openActions(player, "Verlorene · " + village.name(), "Nur nachweislich verstorbene Bewohner stehen hier.", actions);
    }

    public void openResident(Player player, Village village, Resident resident) {
        openResident(player, village, resident, () -> openWorkers(player, village));
    }

    public void openResident(Player player, Village village, Resident resident, Runnable back) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        actions.add(UiAction.of(Material.RED_BED, "Bett zuweisen", () -> residents.assignBed(player, village, resident),
                resident.hasBed() ? "Neues freies Bett suchen" : "Bett ist erforderlich"));
        actions.add(UiAction.of(Material.ANVIL, "Als Arbeiter zuweisen", () -> openResidentAssign(player, village, resident, back),
                "Arbeiterhütte im Dorf wählen"));
        actions.add(UiAction.of(Material.ENDER_PEARL, "Zur Glocke teleportieren", () -> {
            player.closeInventory();
            residents.teleportToBell(player, village, resident);
        }, "Teleportiert diesen Bewohner auf einen sicheren Platz neben die Dorfglocke."));
        actions.add(UiAction.of(Material.STRUCTURE_VOID, "Aus Register entfernen", () -> {
            player.closeInventory();
            if (residents.canManage(player, village)) {
                workers.removeVillager(resident.villager());
                residents.removeResident(player, village, resident);
            }
        }, "Villager bleibt am Leben; Arbeits-, Bett- und Glockenzuordnung wird gelöscht."));
        Worker assigned = workers.workers(village.id()).stream().filter(worker -> worker.villager().equals(resident.villager()))
                .findFirst().orElse(null);
        if (assigned != null) {
            construction.building(assigned.buildingId()).ifPresentOrElse(building ->
                    actions.add(UiAction.of(Material.ANVIL,
                            "Arbeitsplatz öffnen: " + building.type().displayName() + " #" + building.id(),
                            () -> openBuildingInfo(player, village, building,
                                    () -> openResident(player, village, resident, back)),
                            "Beruf: " + jobLabel(assigned.job()), "Zurück führt zu diesem Bewohner.")),
                    () -> actions.add(UiAction.of(Material.BOOK, "Arbeitsplatz nicht mehr vorhanden", () -> { },
                            "Gebäude #" + assigned.buildingId())));
            actions.add(UiAction.of(Material.BARRIER, "Arbeitszuweisung aufheben",
                    () -> workers.unassign(player, village, assigned.id())));
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", back));
        openActions(player, resident.displayLabel(), residentText(village, resident, assigned), actions);
    }

    public void openResidentAssign(Player player, Village village, Resident resident) {
        openResidentAssign(player, village, resident, () -> openResident(player, village, resident));
    }

    private void openResidentAssign(Player player, Village village, Resident resident, Runnable back) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        for (Building building : construction.buildings(village.id())) {
            if (building.type().workplace()) {
                actions.add(UiAction.of(Material.ANVIL, "Zuweisen: " + building.type().displayName(),
                        () -> workers.assignResident(player, village, building.id(), resident.villager()),
                        "Gebäude #" + building.id()));
            }
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", back));
        openActions(player, "Arbeitsplatz wählen", "Vorhandene Arbeiterhütten werden angeboten.", actions);
    }

    private String residentText(Village village, Resident resident, Worker assigned) {
        StringBuilder text = new StringBuilder();
        text.append("Status: ").append(resident.status()).append("\n");
        text.append("Bett: ").append(resident.hasBed() ? "zugewiesen" : "fehlt").append("\n");
        text.append("Meeting-Point: ").append(resident.meetingPoint() == null ? "nicht gesetzt" : "gesetzt").append("\n");
        if (assigned != null) {
            text.append("Beruf: ").append(assigned.job()).append(" · Gebäude #").append(assigned.buildingId()).append("\n");
            construction.building(assigned.buildingId()).ifPresent(building -> {
                org.bukkit.Location jobSite = construction.jobSiteLocation(building);
                if (jobSite != null) {
                    text.append("Job-Site: ").append(jobSite.getBlockX()).append("/")
                            .append(jobSite.getBlockY()).append("/").append(jobSite.getBlockZ()).append("\n");
                }
            });
        }
        java.util.List<String> missing = new java.util.ArrayList<>();
        if (!resident.hasBed()) missing.add("Bett");
        if (construction.buildings(village.id()).stream().noneMatch(building -> building.type().workplace())) {
            missing.add("Farm oder Mine");
        }
        if (storage.balances(village.id()).getOrDefault(ResourceType.NAHRUNG, 0) <= 0) {
            missing.add("Nahrung im Rathaus");
        }
        text.append(missing.isEmpty() ? "Bereit zur Zuweisung." : "Fehlt: " + String.join(", ", missing));
        return text.toString();
    }

    public void openResearch(Player player, Village village) {
        if (construction.buildings(village.id()).stream().noneMatch(building -> building.type() == BlueprintType.BIBLIOTHEK)) {
            Msg.error(player, "Baue zuerst eine Bibliothek. Danach öffnest du die Forschung über ihr Kistenmenü oder das Dorfmenü.");
            return;
        }
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        for (ResearchService.ResearchDefinition definition : research.definitions()) {
            eu.praxios.blocklords.model.ResearchProject project = research.projects(village.id()).stream()
                    .filter(candidate -> candidate.key().equals(definition.key())).findFirst().orElse(null);
            Runnable action = project == null ? () -> research.startResearch(player, village, definition.key()) : () -> { };
            String requirement = definition.requiredBuilding() == null
                    ? "Benötigt Bibliothek und Level " + definition.requiredLevel()
                    : "Benötigt Bibliothek, Level " + definition.requiredLevel() + " und "
                    + definition.requiredBuilding().displayName();
            String status = project == null ? "Noch nicht gestartet" : "Status: " + project.status()
                    + " · Ende: " + java.time.Instant.ofEpochMilli(project.finishesAt());
            actions.add(UiAction.of(project == null ? Material.ENCHANTED_BOOK : Material.BOOK,
                    definition.displayName() + " erforschen", action,
                    "Kosten: " + ResearchService.costText(definition), requirement, status));
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> openVillage(player, village)));
        openActions(player, "Forschung · " + village.name(), "Bibliotheks-Upgrades erscheinen nach Abschluss als Bauplan.", actions);
    }

    public void openBuildingInfo(Player player, Village village, Building building) {
        openBuildingInfo(player, village, building, () -> openVillage(player, village));
    }

    public void openBuildingInfo(Player player, Village village, Building building, Runnable back) {
        java.util.List<UiAction> actions = new java.util.ArrayList<>();
        actions.add(UiAction.of(Material.BOOK, "Gebäudeinformationen", () -> { },
                "Typ: " + building.type().displayName(), "Gebäude-Level: " + building.level(),
                "Dorf-Level: " + village.level() + " · XP: " + village.xp()));
        if (building.type() == BlueprintType.BAUHUETTE && builders != null) {
            boolean enabled = builders.autoEnabled(building.id());
            actions.add(UiAction.of(Material.LEVER, "Build auto: " + (enabled ? "ON" : "OFF"),
                    () -> builders.setAuto(player, village, building.id(), !enabled,
                            () -> openBuildingInfo(player, village, building, back)),
                    "Steuert alle Angestellten dieser Bauhütte.",
                    "Befehl: /bl build auto " + building.id() + " " + !enabled));
        }
        if (building.type().workplace()) {
            java.util.List<Worker> assigned = workers.workers(village.id()).stream()
                    .filter(worker -> worker.buildingId() == building.id())
                    .sorted(java.util.Comparator.comparingLong(Worker::id)).toList();
            if (assigned.isEmpty()) {
                actions.add(UiAction.of(Material.BOOK, "Noch keine Arbeiter", () -> { },
                        "Bewohner über das Bewohnermenü dieser Hütte zuweisen."));
            }
            int number = 1;
            for (Worker worker : assigned) {
                Resident resident = residents.living(village.id()).stream()
                        .filter(candidate -> candidate.villager().equals(worker.villager())).findFirst().orElse(null);
                String itemName = "Arbeiter #" + number++;
                if (resident == null) {
                    actions.add(UiAction.of(Material.NAME_TAG, itemName, () -> { },
                            "Bewohner nicht mehr im Register · Arbeiter-ID " + worker.id()));
                } else {
                    java.util.List<String> lore = new java.util.ArrayList<>();
                    lore.add(resident.displayLabel());
                    lore.add("Anklicken, um das Menü des Villagers zu öffnen.");
                    if (worker.job() == Worker.Job.BUILDER && builders != null) {
                        builders.assignmentForWorker(worker.id()).ifPresentOrElse(
                                assignment -> lore.add("Auftrag: Baustelle #" + assignment.siteId()),
                                () -> lore.add("Noch kein Baustellenauftrag"));
                        lore.add("Status: " + builders.statusLabel(worker.id()));
                    }
                    actions.add(UiAction.of(Material.NAME_TAG, itemName,
                            () -> openResident(player, village, resident,
                                    () -> openBuildingInfo(player, village, building, back)),
                            lore.toArray(new String[0])));
                }
            }
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", back::run));
        openActions(player, building.type().displayName() + " · " + village.name(),
                "Baustelle abgeschlossen. Die Kiste bleibt als Informations- und Restmaterialpunkt erhalten.", actions);
    }

    public void openActions(Player player, String title, String content, java.util.List<UiAction> actions) {
        openActions(player, title, content, actions, "GENERIC");
    }

    public void openActions(Player player, String title, String content, java.util.List<UiAction> actions, String menuId) {
        if (bedrockAvailable(player)) {
            bedrock.openActions(player, title, content, actions);
            return;
        }
        int size = Math.max(9, Math.min(54, ((actions.size() + 8) / 9) * 9));
        ActionMenuHolder holder = new ActionMenuHolder(actions, menuId);
        Inventory inventory = Bukkit.createInventory(holder, size, Component.text(title));
        holder.inventory(inventory);
        for (int index = 0; index < actions.size(); index++) {
            UiAction action = actions.get(index);
            ItemStack display = item(action.icon(), action.name(), action.lore().toArray(new String[0]));
            if (action.glint()) {
                ItemMeta meta = display.getItemMeta();
                meta.setEnchantmentGlintOverride(true);
                display.setItemMeta(meta);
            }
            inventory.setItem(index, display);
        }
        ItemStack filler = item(Material.LIGHT_GRAY_STAINED_GLASS_PANE, " ");
        for (int index = actions.size(); index < size; index++) {
            inventory.setItem(index, filler);
        }
        player.openInventory(inventory);
    }

    public void handleStorageItemClick(Player player, ItemStack clicked, boolean rightClick) {
        if (clicked == null) return;
        Village village = villages.at(player.getLocation()).orElse(null);
        if (village == null) {
            Msg.error(player, "Du befindest dich in keinem BlockLords-Dorf.");
            return;
        }
        ResourceType resource = ResourceType.from(clicked.getType()).orElse(null);
        if (resource == null) {
            Msg.error(player, "Dieses Item kann nicht im Dorfvorrat eingelagert werden.");
            return;
        }
        storage.deposit(player, village, resource, rightClick ? 1 : clicked.getAmount());
        refreshStorageView(player, village);
    }

    private void refreshStorageView(Player player, Village village) {
        tasks.syncLater(() -> {
            if (net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(player.getOpenInventory().title()).startsWith("Vorrat · ")) {
                openStorage(player, village);
            }
        }, 4L);
    }

    private String remaining(BuildSite site) {
        return site.required().keySet().stream().filter(resource -> site.remaining(resource) > 0)
                .map(resource -> site.remaining(resource) + " " + resource.displayName())
                .reduce((left, right) -> left + ", " + right).orElse("bereit");
    }

    public void handleClick(Player player, MenuContext context, int slot) {
        if (slot == 22) {
            player.closeInventory();
            if (context.type() == MenuContext.MenuType.FOUND_NAME) {
                Msg.info(player, "Eigener Dorfname: /bl found <Dorfname> — visiere dazu die Glocke erneut an.");
            }
            return;
        }
        Block bell = bell(context.bell());
        if (bell == null) {
            player.closeInventory();
            Msg.error(player, "Die Welt dieser Glocke ist derzeit nicht geladen.");
            return;
        }
        switch (context.type()) {
            case UNCLAIMED -> {
                if (slot == 13) founding.startQuest(player, bell);
                if (slot == 15) openFoundNames(player, bell);
            }
            case FOUND_NAME -> {
                if (slot == 18) {
                    openUnclaimed(player, bell);
                    return;
                }
                int index = switch (slot) {
                    case 11 -> 0;
                    case 13 -> 1;
                    case 15 -> 2;
                    default -> -1;
                };
                if (index >= 0 && index < context.names().size()) {
                    player.closeInventory();
                    founding.found(player, bell, context.names().get(index), village -> openVillage(player, village));
                }
            }
            case VILLAGE -> {
                if (slot == 15) {
                    villages.byId(context.villageId()).ifPresent(village -> scanner.requestAndNotify(village, player));
                }
            }
        }
    }

    private Block bell(ClaimRegion region) {
        World world = Bukkit.getWorld(region.world());
        return world == null ? null : world.getBlockAt(region.bellX(), region.bellY(), region.bellZ());
    }

    public void handleQuestUpdate(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof MenuHolder holder
                && holder.context().type() == MenuContext.MenuType.UNCLAIMED) {
            Block bell = bell(holder.context().bell());
            if (bell != null) openUnclaimed(player, bell);
        }
    }

    private boolean bedrockAvailable(Player player) {
        return bedrock != null && bedrock.available(player, config.get().bedrockForms());
    }

    private String[] levelLore(Village village) {
        if (village.level() >= 10) {
            return new String[]{"[x] Höchstes Level erreicht", village.xp() + " XP"};
        }
        int required = eu.praxios.blocklords.repository.VillageRepository.xpForNextLevel(village.level());
        int missing = Math.max(0, required - village.xp());
        return new String[]{
                "[x] Aktuelles Level: " + village.level() + " · " + village.xp() + " XP",
                "[ ] Level " + (village.level() + 1) + ": " + required + " XP (noch " + missing + ")",
                "Freischaltung: " + nextLevelUnlock(village.level() + 1)
        };
    }

    private String nextLevelUnlock(int level) {
        return Arrays.stream(BlueprintType.values())
                .filter(type -> type.requiredLevel() == level)
                .map(BlueprintType::displayName)
                .reduce((left, right) -> left + ", " + right)
                .orElse("Weitere Entwicklung folgt in späteren Phasen.");
    }

    private String statsText(Village village) {
        return scanner.fresh(village).map(stats -> stats.villagers() + " Bewohner, " + stats.beds() + " Betten, "
                        + stats.loadedChunks() + "/" + stats.totalChunks() + " Chunks" + (stats.complete() ? "" : " (unvollständig)"))
                .orElse("Noch keine aktuelle Vermessung.");
    }

    private String ownerName(Village village) {
        String name = Bukkit.getOfflinePlayer(village.owner()).getName();
        return name == null ? village.owner().toString().substring(0, 8) : name;
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GOLD));
        meta.lore(Arrays.stream(lore).map(line -> Component.text(line, NamedTextColor.GRAY)).toList());
        item.setItemMeta(meta);
        return item;
    }
}
