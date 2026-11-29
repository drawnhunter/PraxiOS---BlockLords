package eu.praxios.blocklords.ui;

import eu.praxios.blocklords.model.PersonalPlot;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.PersonalPlotService;
import eu.praxios.blocklords.service.VillageService;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class PersonalPlotUiService {
    private final PersonalPlotService plots;
    private final VillageService villages;
    private final UiService ui;

    public PersonalPlotUiService(PersonalPlotService plots, VillageService villages, UiService ui) {
        this.plots = plots;
        this.villages = villages;
        this.ui = ui;
    }

    public void open(Player player, Village village) {
        open(player, village, 0);
    }

    private void open(Player player, Village village, int requestedPage) {
        if (plots == null) {
            Msg.error(player, "Parzellen sind nicht verfügbar.");
            return;
        }
        boolean manage = villages.role(village.id(), player.getUniqueId()) == Role.LANDHERR;
        List<PersonalPlot> entries = plots.list(village).stream()
                .filter(plot -> manage || plot.owner().equals(player.getUniqueId()))
                .sorted(Comparator.comparing(PersonalPlot::id)).toList();
        if (entries.isEmpty() && !manage) {
            Msg.info(player, "Du besitzt in diesem Dorf keine persönliche Parzelle.");
            return;
        }
        int pageSize = 8;
        int maxPage = Math.max(0, (entries.size() - 1) / pageSize);
        int page = Math.max(0, Math.min(maxPage, requestedPage));
        int start = page * pageSize;
        int end = Math.min(entries.size(), start + pageSize);
        List<UiAction> actions = new ArrayList<>();
        for (PersonalPlot plot : entries.subList(start, end)) {
            actions.add(UiAction.of(Material.OAK_DOOR,
                    "#" + plot.id() + " · " + displayName(plot.owner()),
                    () -> {
                        if (manage) confirm(player, village, page, plot);
                    }, plots.status(plot), "Chunk: " + plot.key().chunkX() + "/" + plot.key().chunkZ(),
                    manage ? "Freigabe nur nach Bestätigung und Abholfrist." : "Nur eigene Informationen."));
        }
        if (manage) {
            actions.add(UiAction.of(Material.WRITABLE_BOOK, "Zuweisung per Befehl", () -> { },
                    "Gehe in den gewünschten geclaimten Chunk.",
                    "/bl plot assign <Spieler> confirm"));
        }
        if (page > 0) actions.add(UiAction.of(Material.ARROW, "Zurück · Seite " + page,
                () -> open(player, village, page - 1)));
        if (end < entries.size()) actions.add(UiAction.of(Material.ARROW, "Weiter · Seite " + (page + 2),
                () -> open(player, village, page + 1)));
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> ui.openVillage(player, village)));
        ui.openActions(player, "Parzellen · " + village.name(), "Private Chunks und Abholfristen · Seite "
                + (page + 1) + "/" + (maxPage + 1), actions);
    }

    private void confirm(Player player, Village village, int page, PersonalPlot plot) {
        ui.openActions(player, "Parzelle #" + plot.id() + " freigeben",
                plots.status(plot) + " · Es werden keine Blöcke oder Items gelöscht.", List.of(
                        UiAction.of(Material.EMERALD, "Bestätigen", () -> plots.release(player, plot.id(), true,
                                () -> open(player, village, page))),
                        UiAction.of(Material.BARRIER, "Abbrechen", () -> open(player, village, page))));
    }

    private String displayName(UUID playerId) {
        Player online = Bukkit.getPlayer(playerId);
        if (online != null) return online.getName();
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name == null ? playerId.toString().substring(0, 8) : name;
    }
}
