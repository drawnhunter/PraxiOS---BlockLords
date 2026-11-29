package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.MemberInvitation;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.MemberRepository;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class MemberService {
    private final JavaPlugin plugin;
    private final MemberRepository repository;
    private final VillageService villages;
    private final TaskRunner tasks;
    private final AuditService audit;

    public MemberService(JavaPlugin plugin, MemberRepository repository, VillageService villages,
                         TaskRunner tasks, AuditService audit) {
        this.plugin = plugin;
        this.repository = repository;
        this.villages = villages;
        this.tasks = tasks;
        this.audit = audit;
    }

    public void invite(Player actor, Village village, UUID targetId, Role role, Runnable reopened) {
        if (!canManage(actor, village)) return;
        submit(actor, () -> repository.invite(village.id(), targetId, actor.getUniqueId(), role, System.currentTimeMillis()),
                invitation -> {
                    audit.log(actor, "MEMBER_INVITED", displayName(targetId) + " · Dorf #" + village.id() + " · "
                            + role.displayName());
                    Msg.success(actor, displayName(targetId) + " wurde als " + role.displayName() + " eingeladen.");
                    Player target = Bukkit.getPlayer(targetId);
                    if (target != null) Msg.info(target, "Einladung zu '" + village.name()
                            + "' als " + role.displayName() + " · /bl invitations");
                }, reopened);
    }

    public void accept(Player player, long invitationId, Runnable reopened) {
        submit(player, () -> repository.accept(invitationId, player.getUniqueId(), System.currentTimeMillis()), invitation -> {
            villages.byId(invitation.villageId()).ifPresent(village -> {
                audit.log(player, "MEMBER_INVITE_ACCEPTED", "Dorf #" + village.id() + " · Einladung #" + invitation.id()
                        + " · " + invitation.role().displayName());
                Msg.success(player, "Du bist nun " + invitation.role().displayName() + " von '" + village.name() + "'.");
                auditReactivated(player, village.id(), player.getUniqueId());
            });
        }, reopened);
    }

    public void decline(Player player, long invitationId, Runnable reopened) {
        submit(player, () -> repository.decline(invitationId, player.getUniqueId(), System.currentTimeMillis()), invitation -> {
            audit.log(player, "MEMBER_INVITE_DECLINED", "Dorf #" + invitation.villageId() + " · Einladung #"
                    + invitation.id());
            Msg.success(player, "Einladung zu Dorf #" + invitation.villageId() + " abgelehnt.");
        }, reopened);
    }

    public void revoke(Player actor, Village village, long invitationId, Runnable reopened) {
        if (!canManage(actor, village)) return;
        submit(actor, () -> repository.revoke(invitationId, village.id(), System.currentTimeMillis()), invitation -> {
            audit.log(actor, "MEMBER_INVITE_REVOKED", "Dorf #" + village.id() + " · Einladung #" + invitation.id()
                    + " · " + displayName(invitation.playerId()));
            Msg.success(actor, "Einladung #" + invitation.id() + " wurde widerrufen.");
        }, reopened);
    }

    public void changeRole(Player actor, Village village, UUID targetId, Role role, boolean confirmed, Runnable reopened) {
        if (!canManage(actor, village)) return;
        if (!confirmed) {
            Msg.error(actor, "Bitte bestätige die Rollenänderung mit /bl role " + village.id() + " "
                    + displayName(targetId) + " " + role.name() + " confirm");
            return;
        }
        Role previous = villages.role(village.id(), targetId);
        submit(actor, () -> repository.changeRole(village.id(), targetId, role), updated -> {
            audit.log(actor, "MEMBER_ROLE_CHANGED", "Dorf #" + village.id() + " · " + displayName(targetId)
                    + " → " + updated.displayName());
            Msg.success(actor, displayName(targetId) + " ist nun " + updated.displayName() + ".");
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) {
                Msg.info(target, "Deine Rolle in '" + village.name() + "' ist nun " + updated.displayName() + ".");
            }
            if (previous == Role.ASYL && updated != Role.ASYL) auditReactivated(actor, village.id(), targetId);
        }, reopened);
    }

    public void remove(Player actor, Village village, UUID targetId, boolean confirmed, Runnable reopened) {
        if (!canManage(actor, village)) return;
        if (!confirmed) {
            Msg.error(actor, "Bitte bestätige die Entfernung mit /bl remove " + village.id() + " "
                    + displayName(targetId) + " confirm");
            return;
        }
        submit(actor, () -> repository.remove(village.id(), targetId), removed -> {
            audit.log(actor, "MEMBER_REMOVED", "Dorf #" + village.id() + " · " + displayName(targetId)
                    + " · bisher " + removed.displayName());
            Msg.success(actor, displayName(targetId) + " wurde aus '" + village.name() + "' entfernt. Persönliche Daten bleiben erhalten.");
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) Msg.info(target, "Deine Mitgliedschaft in '" + village.name() + "' wurde beendet.");
        }, reopened);
    }

    public void leave(Player player, Village village, boolean confirmed, Runnable reopened) {
        Role role = villages.role(village.id(), player.getUniqueId());
        if (role == null) {
            Msg.error(player, "Du bist kein Mitglied dieses Dorfes.");
            return;
        }
        if (role == Role.LANDHERR) {
            Msg.error(player, "Der Landherr muss das Dorf zuerst geordnet übertragen.");
            return;
        }
        if (!confirmed) {
            Msg.error(player, "Bitte bestätige den Austritt mit /bl leave " + village.id() + " confirm");
            return;
        }
        submit(player, () -> repository.remove(village.id(), player.getUniqueId()), removed -> {
            audit.log(player, "MEMBER_LEFT", "Dorf #" + village.id() + " · bisher " + removed.displayName());
            Msg.success(player, "Du hast '" + village.name() + "' verlassen. Persönliche Daten bleiben erhalten.");
        }, reopened);
    }

    public void pendingForPlayer(Player player, Consumer<List<MemberInvitation>> callback) {
        tasks.database(() -> repository.pendingForPlayer(player.getUniqueId()), callback,
                error -> fail(player, error));
    }

    public void pendingForVillage(Player player, Village village, Consumer<List<MemberInvitation>> callback) {
        if (!canManage(player, village)) return;
        tasks.database(() -> repository.pendingForVillage(village.id()), callback, error -> fail(player, error));
    }

    public void sendPendingHint(Player player) {
        pendingForPlayer(player, invitations -> {
            if (player.isOnline() && !invitations.isEmpty()) {
                Msg.info(player, "Du hast " + invitations.size() + " offene Dorfeinladungen · /bl invitations");
            }
        });
    }

    private void auditReactivated(Player actor, long villageId, UUID playerId) {
        villages.personalPlots(villageId).stream()
                .filter(plot -> plot.owner().equals(playerId)
                        && plot.status() == eu.praxios.blocklords.model.PersonalPlot.Status.ASSIGNED)
                .forEach(plot -> audit.log(actor, "PLOT_REACTIVATED", "Parzelle #" + plot.id() + " · Dorf #" + villageId));
    }

    private boolean canManage(Player player, Village village) {
        if (villages.role(village.id(), player.getUniqueId()) == Role.LANDHERR) return true;
        Msg.error(player, "Nur der Landherr darf Mitglieder, Rollen und Einladungen verwalten.");
        return false;
    }

    private <T> void submit(Player player, Callable<T> action, Consumer<T> success, Runnable reopened) {
        tasks.database(action, result -> villages.refresh(() -> {
            success.accept(result);
            reopened.run();
        }), error -> fail(player, error));
    }

    private void fail(Player player, Throwable error) {
        Msg.error(player, "Mitgliederaktion fehlgeschlagen: " + error.getMessage());
        plugin.getLogger().warning("Mitgliederaktion fehlgeschlagen: " + error.getMessage());
    }

    private String displayName(UUID playerId) {
        Player online = Bukkit.getPlayer(playerId);
        if (online != null) return online.getName();
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name == null ? playerId.toString().substring(0, 8) : name;
    }
}
