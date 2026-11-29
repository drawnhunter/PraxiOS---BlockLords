package eu.praxios.blocklords.repository;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.model.MemberInvitation;
import eu.praxios.blocklords.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class MemberRepository {
    private final Database database;
    private final PersonalPlotRepository personalPlots;

    public MemberRepository(Database database) {
        this.database = database;
        this.personalPlots = new PersonalPlotRepository(database);
    }

    public Optional<MemberInvitation> byId(long invitationId) throws Exception {
        return database.read(connection -> find(connection, invitationId));
    }

    public List<MemberInvitation> pendingForPlayer(UUID playerId) throws Exception {
        return database.read(connection -> pending(connection, "player_uuid=?", playerId.toString(), null));
    }

    public List<MemberInvitation> pendingForVillage(long villageId) throws Exception {
        return database.read(connection -> pending(connection, "village_id=?", Long.toString(villageId), null));
    }

    public MemberInvitation invite(long villageId, UUID playerId, UUID invitedBy, Role role, long now) throws Exception {
        if (role != Role.BUERGER && role != Role.ASYL) {
            throw new IllegalArgumentException("Einladungen sind nur als Bürger oder Asyl möglich.");
        }
        if (playerId.equals(invitedBy)) throw new IllegalArgumentException("Du kannst dich nicht selbst einladen.");
        return database.inTransaction(connection -> {
            if (!villageExists(connection, villageId)) throw new IllegalArgumentException("Das Dorf existiert nicht.");
            if (memberRole(connection, villageId, playerId) != null) {
                throw new IllegalStateException("Dieser Spieler ist bereits Mitglied dieses Dorfes.");
            }
            if (role == Role.BUERGER && mainVillage(connection, playerId) != null) {
                throw new IllegalStateException("Dieser Spieler hat bereits eine Hauptmitgliedschaft in einem Dorf.");
            }
            if (pendingByVillageAndPlayer(connection, villageId, playerId).isPresent()) {
                throw new IllegalStateException("Für diesen Spieler besteht bereits eine offene Einladung in diesem Dorf.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO member_invitations(village_id, player_uuid, invited_by, role, status, created_at) "
                            + "VALUES (?, ?, ?, ?, 'PENDING', ?)", Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, villageId);
                statement.setString(2, playerId.toString());
                statement.setString(3, invitedBy.toString());
                statement.setString(4, role.name());
                statement.setLong(5, now);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new IllegalStateException("SQLite hat keine Einladungs-ID zurückgegeben.");
                    return new MemberInvitation(keys.getLong(1), villageId, playerId, invitedBy, role,
                            MemberInvitation.Status.PENDING, now, null);
                }
            }
        });
    }

    public MemberInvitation accept(long invitationId, UUID playerId, long now) throws Exception {
        return database.inTransaction(connection -> {
            MemberInvitation invitation = find(connection, invitationId)
                    .orElseThrow(() -> new IllegalArgumentException("Diese Einladung existiert nicht."));
            if (!invitation.playerId().equals(playerId)) {
                throw new IllegalArgumentException("Diese Einladung ist nicht für dich bestimmt.");
            }
            if (invitation.status() != MemberInvitation.Status.PENDING) {
                throw new IllegalStateException("Diese Einladung wurde bereits erledigt.");
            }
            if (memberRole(connection, invitation.villageId(), playerId) != null) {
                throw new IllegalStateException("Du bist bereits Mitglied dieses Dorfes.");
            }
            if (invitation.role() == Role.BUERGER && mainVillage(connection, playerId) != null) {
                throw new IllegalStateException("Du hast bereits eine Hauptmitgliedschaft in einem anderen Dorf.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO members(village_id, player_uuid, role, joined_at) VALUES (?, ?, ?, ?)")) {
                statement.setLong(1, invitation.villageId());
                statement.setString(2, playerId.toString());
                statement.setString(3, invitation.role().name());
                statement.setLong(4, now);
                statement.executeUpdate();
            }
            if (invitation.role() != Role.ASYL) {
                personalPlots.reactivate(connection, invitation.villageId(), playerId);
            }
            updateStatus(connection, invitationId, MemberInvitation.Status.ACCEPTED, now);
            return copyWithStatus(invitation, MemberInvitation.Status.ACCEPTED, now);
        });
    }

    public MemberInvitation decline(long invitationId, UUID playerId, long now) throws Exception {
        return database.inTransaction(connection -> {
            MemberInvitation invitation = pending(connection, invitationId);
            if (!invitation.playerId().equals(playerId)) {
                throw new IllegalArgumentException("Diese Einladung ist nicht für dich bestimmt.");
            }
            updateStatus(connection, invitationId, MemberInvitation.Status.DECLINED, now);
            return copyWithStatus(invitation, MemberInvitation.Status.DECLINED, now);
        });
    }

    public MemberInvitation revoke(long invitationId, long villageId, long now) throws Exception {
        return database.inTransaction(connection -> {
            MemberInvitation invitation = pending(connection, invitationId);
            if (invitation.villageId() != villageId) {
                throw new IllegalArgumentException("Diese Einladung gehört nicht zu diesem Dorf.");
            }
            updateStatus(connection, invitationId, MemberInvitation.Status.REVOKED, now);
            return copyWithStatus(invitation, MemberInvitation.Status.REVOKED, now);
        });
    }

    public Role changeRole(long villageId, UUID playerId, Role newRole) throws Exception {
        if (newRole == null || newRole == Role.LANDHERR) {
            throw new IllegalArgumentException("Rollen können nur auf Asyl, Bürger oder Gefolgsmann gesetzt werden.");
        }
        return database.inTransaction(connection -> {
            Role current = memberRole(connection, villageId, playerId);
            if (current == null) throw new IllegalArgumentException("Dieser Spieler ist kein Mitglied dieses Dorfes.");
            if (current == Role.LANDHERR) {
                throw new IllegalArgumentException("Die Landherr-Rolle wird nur über den geordneten Transfer geändert.");
            }
            if (current == newRole) return current;
            if ((newRole == Role.BUERGER || newRole == Role.GEFOLGSMANN)) {
                Long mainVillage = mainVillage(connection, playerId);
                if (mainVillage != null && mainVillage != villageId) {
                    throw new IllegalStateException("Dieser Spieler hat bereits eine Hauptmitgliedschaft in einem anderen Dorf.");
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE members SET role=? WHERE village_id=? AND player_uuid=?")) {
                statement.setString(1, newRole.name());
                statement.setLong(2, villageId);
                statement.setString(3, playerId.toString());
                statement.executeUpdate();
            }
            if (newRole == Role.ASYL) {
                personalPlots.markFormer(connection, villageId, playerId, System.currentTimeMillis());
            } else {
                personalPlots.reactivate(connection, villageId, playerId);
            }
            return newRole;
        });
    }

    public Role remove(long villageId, UUID playerId) throws Exception {
        return database.inTransaction(connection -> {
            Role current = memberRole(connection, villageId, playerId);
            if (current == null) throw new IllegalArgumentException("Dieser Spieler ist kein Mitglied dieses Dorfes.");
            if (current == Role.LANDHERR) {
                throw new IllegalArgumentException("Der Landherr kann nicht entfernt werden; verwende den geordneten Transfer.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM members WHERE village_id=? AND player_uuid=? AND role <> 'LANDHERR'")) {
                statement.setLong(1, villageId);
                statement.setString(2, playerId.toString());
                if (statement.executeUpdate() != 1) throw new IllegalStateException("Mitgliedschaft konnte nicht entfernt werden.");
            }
            personalPlots.markFormer(connection, villageId, playerId, System.currentTimeMillis());
            return current;
        });
    }

    private Optional<MemberInvitation> pendingByVillageAndPlayer(Connection connection, long villageId, UUID playerId)
            throws Exception {
        List<MemberInvitation> found = pending(connection, "village_id=? AND player_uuid=?",
                Long.toString(villageId), playerId.toString());
        return found.stream().findFirst();
    }

    private List<MemberInvitation> pending(Connection connection, String condition, String first, String second)
            throws Exception {
        List<MemberInvitation> invitations = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM member_invitations WHERE status='PENDING' AND " + condition + " ORDER BY created_at, id")) {
            statement.setString(1, first);
            if (second != null) statement.setString(2, second);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) invitations.add(map(result));
            }
        }
        return invitations;
    }

    private MemberInvitation pending(Connection connection, long invitationId) throws Exception {
        MemberInvitation invitation = find(connection, invitationId)
                .orElseThrow(() -> new IllegalArgumentException("Diese Einladung existiert nicht."));
        if (invitation.status() != MemberInvitation.Status.PENDING) {
            throw new IllegalStateException("Diese Einladung wurde bereits erledigt.");
        }
        return invitation;
    }

    private Optional<MemberInvitation> find(Connection connection, long invitationId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM member_invitations WHERE id=?")) {
            statement.setLong(1, invitationId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    private boolean villageExists(Connection connection, long villageId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM villages WHERE id=?")) {
            statement.setLong(1, villageId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private Role memberRole(Connection connection, long villageId, UUID playerId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT role FROM members WHERE village_id=? AND player_uuid=?")) {
            statement.setLong(1, villageId);
            statement.setString(2, playerId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Role.valueOf(result.getString("role")) : null;
            }
        }
    }

    private Long mainVillage(Connection connection, UUID playerId) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT village_id FROM members WHERE player_uuid=? AND role IN ('BUERGER', 'GEFOLGSMANN')")) {
            statement.setString(1, playerId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong("village_id") : null;
            }
        }
    }

    private void updateStatus(Connection connection, long invitationId, MemberInvitation.Status status, long now)
            throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE member_invitations SET status=?, decided_at=? WHERE id=? AND status='PENDING'")) {
            statement.setString(1, status.name());
            statement.setLong(2, now);
            statement.setLong(3, invitationId);
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException("Die Einladung wurde bereits erledigt.");
            }
        }
    }

    private MemberInvitation copyWithStatus(MemberInvitation invitation, MemberInvitation.Status status, long now) {
        return new MemberInvitation(invitation.id(), invitation.villageId(), invitation.playerId(), invitation.invitedBy(),
                invitation.role(), status, invitation.createdAt(), now);
    }

    private MemberInvitation map(ResultSet result) throws Exception {
        long decidedAt = result.getLong("decided_at");
        return new MemberInvitation(result.getLong("id"), result.getLong("village_id"),
                UUID.fromString(result.getString("player_uuid")), UUID.fromString(result.getString("invited_by")),
                Role.valueOf(result.getString("role")), MemberInvitation.Status.valueOf(result.getString("status")),
                result.getLong("created_at"), result.wasNull() ? null : decidedAt);
    }
}
