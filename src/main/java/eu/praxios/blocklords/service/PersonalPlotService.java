package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.PersonalPlot;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.PersonalPlotRepository;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public final class PersonalPlotService {
    private final JavaPlugin plugin;
    private final PersonalPlotRepository repository;
    private final VillageService villages;
    private final TaskRunner tasks;
    private final AuditService audit;
    private final Supplier<BlockLordsConfig> config;

    public PersonalPlotService(JavaPlugin plugin, PersonalPlotRepository repository, VillageService villages,
                               TaskRunner tasks, AuditService audit, Supplier<BlockLordsConfig> config) {
        this.plugin = plugin;
        this.repository = repository;
        this.villages = villages;
        this.tasks = tasks;
        this.audit = audit;
        this.config = config;
    }

    public Optional<PersonalPlot> at(Location location) {
        return villages.personalAt(location);
    }

    public List<PersonalPlot> list(Village village) {
        return villages.personalPlots(village.id());
    }

    public List<PersonalPlot> own(UUID playerId) {
        return villages.personalPlots().stream().filter(plot -> plot.owner().equals(playerId)).toList();
    }

    public String status(PersonalPlot plot) {
        if (plot.status() == PersonalPlot.Status.ASSIGNED) return "Zugewiesen · volle Besitzerrechte";
        if (plot.status() == PersonalPlot.Status.RELEASED) return "Freigegeben";
        Long end = plot.graceEndsAt(config.get().formerAccessMillis());
        if (end == null) return "Ehemalige Parzelle";
        long remaining = end - System.currentTimeMillis();
        return remaining <= 0 ? "Abholfrist abgelaufen · bereit zur Freigabe"
                : String.format(Locale.GERMANY, "Abholzugriff noch %.1f Stunden", remaining / 3_600_000.0);
    }

    public void assign(Player actor, Village village, UUID targetId, boolean confirmed, Runnable reopened) {
        if (villages.role(village.id(), actor.getUniqueId()) != Role.LANDHERR) {
            Msg.error(actor, "Nur der Landherr darf Parzellen zuweisen.");
            return;
        }
        if (!config.get().plotsEnabled()) {
            Msg.error(actor, "Neue Parzellen-Zuweisungen sind derzeit deaktiviert.");
            return;
        }
        Role targetRole = villages.role(village.id(), targetId);
        if (targetRole != Role.BUERGER && targetRole != Role.GEFOLGSMANN) {
            Msg.error(actor, "Das Ziel muss Bürger oder Gefolgsmann dieses Dorfes sein.");
            return;
        }
        ChunkKey chunk = ChunkKey.at(actor.getLocation());
        Long owner = villages.villageId(chunk);
        if (owner == null || owner != village.id()) {
            Msg.error(actor, "Gehe in den bereits geclaimten Chunk, den du zuweisen möchtest.");
            return;
        }
        if (!confirmed) {
            Msg.error(actor, "Bitte bestätige die Zuweisung mit /bl plot assign " + displayName(targetId) + " confirm");
            return;
        }
        tasks.database(() -> repository.assign(village.id(), targetId, chunk,
                config.get().maxPersonalPerVillage(), System.currentTimeMillis()), plot -> villages.refresh(() -> {
            audit.log(actor, "PLOT_ASSIGNED", "Parzelle #" + plot.id() + " · Dorf #" + village.id()
                    + " · " + displayName(targetId));
            Msg.success(actor, "Parzelle #" + plot.id() + " wurde " + displayName(targetId) + " zugewiesen.");
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) Msg.success(target, "Dir wurde eine persönliche Parzelle in '" + village.name() + "' zugewiesen.");
            reopened.run();
        }), error -> fail(actor, error));
    }

    public void release(Player actor, long plotId, boolean confirmed, Runnable reopened) {
        PersonalPlot plot = villages.personalPlot(plotId).orElse(null);
        if (plot == null) {
            Msg.error(actor, "Diese Parzelle ist nicht mehr aktiv.");
            return;
        }
        if (villages.role(plot.villageId(), actor.getUniqueId()) != Role.LANDHERR) {
            Msg.error(actor, "Nur der Landherr darf diese Parzelle freigeben.");
            return;
        }
        if (!confirmed) {
            Msg.error(actor, "Bestätige mit /bl plot release " + plotId + " confirm");
            return;
        }
        tasks.database(() -> repository.release(plotId, actor.getUniqueId(), System.currentTimeMillis(),
                config.get().formerAccessMillis()), released -> villages.refresh(() -> {
            String action = released.status() == PersonalPlot.Status.FORMER ? "PLOT_GRACE_STARTED" : "PLOT_RELEASED";
            audit.log(actor, action, "Parzelle #" + plotId + " · " + released.status());
            Msg.success(actor, "Parzelle #" + plotId + ": " + status(released));
            Player target = Bukkit.getPlayer(released.owner());
            if (target != null) Msg.info(target, "Deine Parzelle #" + plotId + ": " + status(released));
            reopened.run();
        }), error -> fail(actor, error));
    }

    private String displayName(UUID playerId) {
        Player online = Bukkit.getPlayer(playerId);
        if (online != null) return online.getName();
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name == null ? playerId.toString().substring(0, 8) : name;
    }

    private void fail(Player player, Throwable error) {
        Msg.error(player, "Parzellenaktion fehlgeschlagen: " + error.getMessage());
        plugin.getLogger().warning("Parzellenaktion fehlgeschlagen: " + error.getMessage());
    }
}
