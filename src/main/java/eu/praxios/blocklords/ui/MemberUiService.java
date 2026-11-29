package eu.praxios.blocklords.ui;

import eu.praxios.blocklords.model.MemberInvitation;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.MemberService;
import eu.praxios.blocklords.service.VillageService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class MemberUiService {
    private final MemberService members;
    private final VillageService villages;
    private final UiService ui;

    public MemberUiService(MemberService members, VillageService villages, UiService ui) {
        this.members = members;
        this.villages = villages;
        this.ui = ui;
    }

    public void open(Player player, Village village) {
        open(player, village, 0);
    }

    private void open(Player player, Village village, int page) {
        List<Map.Entry<UUID, Role>> entries = new ArrayList<>(villages.membersOf(village.id()).entrySet());
        entries.sort(Comparator.comparing((Map.Entry<UUID, Role> entry) -> entry.getValue().ordinal())
                .thenComparing(entry -> displayName(entry.getKey()), String.CASE_INSENSITIVE_ORDER));
        boolean manage = villages.role(village.id(), player.getUniqueId()) == Role.LANDHERR;
        List<UiAction> actions = entries.stream().map(entry -> {
            UUID playerId = entry.getKey();
            Role role = entry.getValue();
            return UiAction.of(Material.PLAYER_HEAD, displayName(playerId) + " · " + role.displayName(),
                    () -> {
                        if (manage) openMember(player, village, playerId);
                    }, Bukkit.getPlayer(playerId) != null ? "Online" : "Offline",
                    manage ? "Rolle oder Entfernung verwalten." : "Nur Lesen.");
        }).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        List<UiAction> footer = new ArrayList<>();
        if (manage) {
            footer.add(UiAction.of(Material.WRITABLE_BOOK, "Einladen per Befehl", () -> { },
                    "/bl invite <OnlineSpieler> <BURGER|BUERGER|ASYL>", "Gefolgsmann wird nach der Aufnahme als Rolle gesetzt."));
            footer.add(UiAction.of(Material.PAPER, "Offene Einladungen", () -> openVillageInvitations(player, village, 0)));
        }
        Role ownRole = villages.role(village.id(), player.getUniqueId());
        if (ownRole != null && ownRole != Role.LANDHERR) {
            footer.add(UiAction.of(Material.BARRIER, "Dorf verlassen", () -> openConfirmation(player,
                    "Dorf verlassen", "Persönliche Daten und Besitz bleiben erhalten.",
                    () -> members.leave(player, village, true, () -> ui.openVillage(player, village)),
                    () -> open(player, village))));
        }
        footer.add(UiAction.of(Material.ARROW, "Zurück", () -> ui.openVillage(player, village)));
        show(player, "Mitglieder · " + village.name(), entries.size() + " Mitglieder", actions, page,
                next -> open(player, village, next), footer);
    }

    private void openMember(Player player, Village village, UUID targetId) {
        Role current = villages.role(village.id(), targetId);
        if (current == null) {
            open(player, village);
            return;
        }
        List<UiAction> actions = new ArrayList<>();
        if (current != Role.LANDHERR) {
            for (Role role : List.of(Role.ASYL, Role.BUERGER, Role.GEFOLGSMANN)) {
                if (role == current) continue;
                actions.add(UiAction.of(Material.NAME_TAG, "Rolle: " + role.displayName(), () -> openConfirmation(player,
                                "Rolle ändern: " + role.displayName(),
                                displayName(targetId) + " erhält die Rolle " + role.displayName() + ".",
                                () -> members.changeRole(player, village, targetId, role, true,
                                        () -> openMember(player, village, targetId)),
                                () -> openMember(player, village, targetId)),
                        "Hauptmitgliedschaft wird erneut geprüft."));
            }
            actions.add(UiAction.of(Material.BARRIER, "Mitglied entfernen", () -> openConfirmation(player,
                            "Mitglied entfernen", displayName(targetId) + " verliert die Mitgliedschaft; Besitz bleibt erhalten.",
                            () -> members.remove(player, village, targetId, true, () -> open(player, village)),
                            () -> openMember(player, village, targetId)),
                    "Nur nach ausdrücklicher Bestätigung."));
        }
        actions.add(UiAction.of(Material.ARROW, "Zurück", () -> open(player, village)));
        ui.openActions(player, "Mitglied · " + displayName(targetId), "Aktuelle Rolle: " + current.displayName(), actions);
    }

    public void openInvitations(Player player) {
        openInvitations(player, 0);
    }

    private void openInvitations(Player player, int page) {
        members.pendingForPlayer(player, invitations -> {
            if (!player.isOnline()) return;
            List<UiAction> actions = invitations.stream().map(invitation -> {
                String villageName = villages.byId(invitation.villageId()).map(Village::name)
                        .orElse("Dorf #" + invitation.villageId());
                return UiAction.of(Material.PAPER, villageName + " · " + invitation.role().displayName(),
                        () -> openInvitation(player, invitation), "Einladung #" + invitation.id(),
                        "Von: " + displayName(invitation.invitedBy()), "Ansehen und entscheiden.");
            }).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            List<UiAction> footer = List.of(UiAction.of(Material.ARROW, "Schließen", player::closeInventory));
            show(player, "Dorfeinladungen", invitations.isEmpty() ? "Keine offenen Einladungen."
                    : invitations.size() + " offene Einladungen", actions, page, next -> openInvitations(player, next), footer);
        });
    }

    private void openInvitation(Player player, MemberInvitation invitation) {
        String villageName = villages.byId(invitation.villageId()).map(Village::name)
                .orElse("Dorf #" + invitation.villageId());
        List<UiAction> actions = List.of(
                UiAction.of(Material.EMERALD, "Einladung annehmen",
                        () -> members.accept(player, invitation.id(), () -> openInvitations(player)),
                        "Dorf: " + villageName, "Rolle: " + invitation.role().displayName(),
                        "Erst deine Annahme macht dich zum Mitglied."),
                UiAction.of(Material.BARRIER, "Einladung ablehnen",
                        () -> members.decline(player, invitation.id(), () -> openInvitations(player)),
                        "Keine Kosten oder sonstige Verpflichtungen."),
                UiAction.of(Material.ARROW, "Zurück", () -> openInvitations(player)));
        ui.openActions(player, "Einladung #" + invitation.id(), villageName + " · "
                + invitation.role().displayName() + " · von " + displayName(invitation.invitedBy()), actions);
    }

    private void openVillageInvitations(Player player, Village village, int page) {
        members.pendingForVillage(player, village, invitations -> {
            if (!player.isOnline()) return;
            List<UiAction> actions = invitations.stream().map(invitation -> UiAction.of(Material.PAPER,
                    "Einladung #" + invitation.id() + " · " + displayName(invitation.playerId()),
                    () -> openConfirmation(player, "Einladung widerrufen",
                            displayName(invitation.playerId()) + " kann diese Einladung danach nicht mehr annehmen.",
                            () -> members.revoke(player, village, invitation.id(),
                                    () -> openVillageInvitations(player, village, page)),
                            () -> openVillageInvitations(player, village, page)),
                    "Zielrolle: " + invitation.role().displayName(), "Nach Bestätigung widerrufen."))
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            List<UiAction> footer = List.of(UiAction.of(Material.ARROW, "Zurück", () -> open(player, village)));
            show(player, "Einladungen · " + village.name(), invitations.isEmpty() ? "Keine offenen Einladungen."
                    : invitations.size() + " offene Einladungen", actions, page,
                    next -> openVillageInvitations(player, village, next), footer);
        });
    }

    private void openConfirmation(Player player, String title, String text, Runnable confirmed, Runnable cancelled) {
        ui.openActions(player, title, text, List.of(
                UiAction.of(Material.EMERALD, "Bestätigen", confirmed),
                UiAction.of(Material.BARRIER, "Abbrechen", cancelled)));
    }

    private void show(Player player, String title, String content, List<UiAction> all, int requestedPage,
                      Consumer<Integer> reopened, List<UiAction> footer) {
        int pageSize = 8;
        int maxPage = Math.max(0, (all.size() - 1) / pageSize);
        int page = Math.max(0, Math.min(maxPage, requestedPage));
        int start = page * pageSize;
        int end = Math.min(all.size(), start + pageSize);
        List<UiAction> actions = new ArrayList<>(all.subList(start, end));
        if (page > 0) actions.add(UiAction.of(Material.ARROW, "Zurück · Seite " + page,
                () -> reopened.accept(page - 1)));
        if (end < all.size()) actions.add(UiAction.of(Material.ARROW, "Weiter · Seite " + (page + 2),
                () -> reopened.accept(page + 1)));
        actions.addAll(footer);
        ui.openActions(player, title, content + "\nSeite " + (page + 1) + "/" + (maxPage + 1), actions);
    }

    private String displayName(UUID playerId) {
        Player online = Bukkit.getPlayer(playerId);
        if (online != null) return online.getName();
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name == null ? playerId.toString().substring(0, 8) : name;
    }
}
