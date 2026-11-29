package eu.praxios.blocklords.command;

import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.MemberService;
import eu.praxios.blocklords.service.VillageService;
import eu.praxios.blocklords.ui.UiService;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class MemberCommand {
    private final MemberService members;
    private final VillageService villages;
    private final UiService ui;

    public MemberCommand(MemberService members, VillageService villages, UiService ui) {
        this.members = members;
        this.villages = villages;
        this.ui = ui;
    }

    public void handle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.error(sender, "Diese Aktion benötigt einen Spieler.");
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "members" -> {
                Village village = currentVillage(player);
                if (village != null) ui.openMembers(player, village);
            }
            case "invitations" -> ui.openInvitations(player);
            case "invite" -> invite(player, args);
            case "accept" -> accept(player, args, true);
            case "decline" -> accept(player, args, false);
            case "role" -> role(player, args);
            case "remove" -> remove(player, args);
            case "leave" -> leave(player, args);
            default -> Msg.error(player, "Unbekannte Mitgliederaktion.");
        }
    }

    private void invite(Player player, String[] args) {
        if (args.length < 3) {
            Msg.error(player, "Verwendung: /bl invite <OnlineSpieler> <BURGER|BUERGER|ASYL>");
            return;
        }
        Village village = currentVillage(player);
        if (village == null) return;
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            Msg.error(player, "Der einzuladende Spieler muss online sein.");
            return;
        }
        Role role = parseRole(player, args[2]);
        if (role != null) members.invite(player, village, target.getUniqueId(), role, () -> { });
    }

    private void accept(Player player, String[] args, boolean accepted) {
        Long villageId = parseId(player, args.length > 1 ? args[1] : null);
        if (villageId == null) return;
        members.pendingForPlayer(player, invitations -> {
            var matches = invitations.stream().filter(invitation -> invitation.villageId() == villageId).toList();
            if (matches.size() != 1) {
                Msg.error(player, matches.isEmpty() ? "Für dieses Dorf hast du keine offene Einladung."
                        : "Mehrere offene Einladungen gefunden; bitte nutze /bl invitations.");
                return;
            }
            long invitationId = matches.getFirst().id();
            if (accepted) members.accept(player, invitationId, () -> { });
            else members.decline(player, invitationId, () -> { });
        });
    }

    private void role(Player player, String[] args) {
        if (args.length < 4) {
            Msg.error(player, "Verwendung: /bl role <Dorf-ID> <Spieler> <ASYL|BUERGER|BURGER|GEFOLGSMANN> [confirm]");
            return;
        }
        Long villageId = parseId(player, args[1]);
        if (villageId == null) return;
        Village village = villages.byId(villageId).orElse(null);
        if (village == null) {
            Msg.error(player, "Dorf-ID " + villageId + " existiert nicht.");
            return;
        }
        OfflinePlayer target = knownPlayer(args[2]);
        if (target == null) {
            Msg.error(player, "Spieler ist nicht im bekannten lokalen Spielercache.");
            return;
        }
        Role role = parseRole(player, args[3]);
        if (role != null) {
            members.changeRole(player, village, target.getUniqueId(), role,
                    args.length > 4 && args[4].equalsIgnoreCase("confirm"), () -> { });
        }
    }

    private void remove(Player player, String[] args) {
        if (args.length < 3) {
            Msg.error(player, "Verwendung: /bl remove <Dorf-ID> <Spieler> confirm");
            return;
        }
        Long villageId = parseId(player, args[1]);
        if (villageId == null) return;
        Village village = villages.byId(villageId).orElse(null);
        if (village == null) {
            Msg.error(player, "Dorf-ID " + villageId + " existiert nicht.");
            return;
        }
        OfflinePlayer target = knownPlayer(args[2]);
        if (target == null) {
            Msg.error(player, "Spieler ist nicht im bekannten lokalen Spielercache.");
            return;
        }
        members.remove(player, village, target.getUniqueId(), args[3].equalsIgnoreCase("confirm"), () -> { });
    }

    private void leave(Player player, String[] args) {
        Long villageId = parseId(player, args.length > 1 ? args[1] : null);
        if (villageId == null) return;
        Village village = villages.byId(villageId).orElse(null);
        if (village == null) {
            Msg.error(player, "Dorf-ID " + villageId + " existiert nicht.");
            return;
        }
        members.leave(player, village, args.length > 2 && args[2].equalsIgnoreCase("confirm"), () -> { });
    }

    private Village currentVillage(Player player) {
        Village village = villages.at(player.getLocation()).orElseGet(() -> villages.owned(player.getUniqueId())
                .stream().findFirst().orElse(null));
        if (village == null) Msg.error(player, "Du befindest dich in keinem BlockLords-Dorf und besitzt keines.");
        return village;
    }

    private OfflinePlayer knownPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        for (OfflinePlayer candidate : Bukkit.getOfflinePlayers()) {
            if (name.equalsIgnoreCase(candidate.getName())) return candidate;
        }
        return null;
    }

    private Role parseRole(Player player, String value) {
        String normalized = value.toUpperCase(Locale.ROOT).replace("Ü", "UE");
        if (normalized.equals("BURGER")) normalized = "BUERGER";
        try {
            return Role.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            Msg.error(player, "Unbekannte Rolle: " + value);
            return null;
        }
    }

    private Long parseId(Player player, String value) {
        if (value == null) {
            Msg.error(player, "Bitte gib eine gültige ID an.");
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            Msg.error(player, "Ungültige ID: " + value);
            return null;
        }
    }
}
