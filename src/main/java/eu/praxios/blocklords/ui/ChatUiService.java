package eu.praxios.blocklords.ui;

import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.ChatPreferenceService;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ChatUiService {
    private final ChatPreferenceService chat;
    private final UiService ui;

    public ChatUiService(ChatPreferenceService chat, UiService ui) {
        this.chat = chat;
        this.ui = ui;
    }

    public void open(Player player) {
        open(player, 0);
    }

    private void open(Player player, int requestedPage) {
        if (chat == null) {
            Msg.error(player, "Die Chat-Dorfwahl ist nicht verfügbar.");
            return;
        }
        List<Village> available = chat.eligible(player.getUniqueId());
        if (available.isEmpty()) {
            Msg.info(player, "Du bist in keinem Dorf Landherr oder Mitglied.");
            return;
        }
        Optional<ChatPreferenceService.ChatContext> current = chat.context(player.getUniqueId());
        int pageSize = 8;
        int maxPage = Math.max(0, (available.size() - 1) / pageSize);
        int page = Math.max(0, Math.min(maxPage, requestedPage));
        int start = page * pageSize;
        int end = Math.min(available.size(), start + pageSize);
        List<UiAction> actions = new ArrayList<>();
        for (Village village : available.subList(start, end)) {
            Role role = chat.role(player.getUniqueId(), village.id());
            boolean selected = current.map(context -> context.village().id() == village.id()).orElse(false);
            actions.add(UiAction.of(Material.BELL, village.name() + " · " + role.displayName(),
                    () -> chat.select(player, village.id(), () -> {
                        if (player.isOnline()) open(player, page);
                    }), "Dorf-ID: " + village.id(), selected ? "Aktuelles Chat-Dorf." : "Als Chat-Dorf auswählen.",
                    "Bleibt auch außerhalb des Dorfes aktiv."));
        }
        if (page > 0) {
            actions.add(UiAction.of(Material.ARROW, "Zurück · Seite " + page, () -> open(player, page - 1)));
        }
        if (end < available.size()) {
            actions.add(UiAction.of(Material.ARROW, "Weiter · Seite " + (page + 2), () -> open(player, page + 1)));
        }
        if (chat.hasExplicitSelection(player.getUniqueId())) {
            actions.add(UiAction.of(Material.COMPASS, "Automatisch wählen", () -> chat.reset(player, () -> {
                if (player.isOnline()) open(player);
            }), "Entfernt nur die ausdrücklich gespeicherte Chat-Dorfwahl."));
        }
        actions.add(UiAction.of(Material.ARROW, "Schließen", player::closeInventory));
        ui.openActions(player, "Chat-Dorf", "Festes Dorf und Rolle für den Chat-Prefix.\n"
                + "Kein automatischer Wechsel beim Betreten eines Dorfes.\n"
                + "Seite " + (page + 1) + "/" + (maxPage + 1), actions);
    }
}
