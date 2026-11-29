package eu.praxios.blocklords.command;

import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.PersonalPlotService;
import eu.praxios.blocklords.service.VillageService;
import eu.praxios.blocklords.ui.UiService;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class PlotCommand {
    private final PersonalPlotService plots;
    private final VillageService villages;
    private final UiService ui;

    public PlotCommand(PersonalPlotService plots, VillageService villages, UiService ui) {
        this.plots = plots;
        this.villages = villages;
        this.ui = ui;
    }

    public void handle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.error(sender, "Diese Aktion benötigt einen Spieler.");
            return;
        }
        Village village = villages.at(player.getLocation()).orElseGet(() -> villages.owned(player.getUniqueId())
                .stream().findFirst().orElse(null));
        if (village == null) {
            Msg.error(player, "Du befindest dich in keinem BlockLords-Dorf und besitzt keines.");
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "info";
        switch (action) {
            case "info", "list" -> {
                if (action.equals("list") && villages.role(village.id(), player.getUniqueId()) != Role.LANDHERR) {
                    Msg.error(player, "Nur der Landherr sieht die vollständige Parzellenliste.");
                    return;
                }
                ui.openPersonalPlots(player, village);
            }
            case "assign" -> assign(player, village, args);
            case "release" -> release(player, args);
            default -> Msg.error(player, "Verwendung: /bl plot [info|list|assign <Spieler> [confirm]|release <ID> confirm]");
        }
    }

    private void assign(Player player, Village village, String[] args) {
        if (args.length < 3) {
            Msg.error(player, "Verwendung: /bl plot assign <Spieler> [confirm]");
            return;
        }
        OfflinePlayer target = knownPlayer(args[2]);
        if (target == null) {
            Msg.error(player, "Spieler ist nicht im bekannten lokalen Spielercache.");
            return;
        }
        plots.assign(player, village, target.getUniqueId(), args.length > 3 && args[3].equalsIgnoreCase("confirm"),
                () -> { });
    }

    private void release(Player player, String[] args) {
        if (args.length < 3) {
            Msg.error(player, "Verwendung: /bl plot release <Plot-ID> confirm");
            return;
        }
        try {
            plots.release(player, Long.parseLong(args[2]), args.length > 3 && args[3].equalsIgnoreCase("confirm"),
                    () -> { });
        } catch (NumberFormatException exception) {
            Msg.error(player, "Ungültige Parzellen-ID: " + args[2]);
        }
    }

    private OfflinePlayer knownPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        for (OfflinePlayer candidate : Bukkit.getOfflinePlayers()) {
            if (name.equalsIgnoreCase(candidate.getName())) return candidate;
        }
        return null;
    }
}
