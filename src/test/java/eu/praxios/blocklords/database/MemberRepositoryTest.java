package eu.praxios.blocklords.database;

import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.MemberInvitation;
import eu.praxios.blocklords.model.ResourceType;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.MemberRepository;
import eu.praxios.blocklords.repository.OwnershipRepository;
import eu.praxios.blocklords.repository.StorageRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class MemberRepositoryTest {
    @TempDir Path temp;
    private Database database;
    private VillageRepository villages;
    private MemberRepository members;
    private Village first;
    private Village second;
    private final UUID owner = UUID.randomUUID();
    private final UUID otherOwner = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @BeforeEach
    void setup() throws Exception {
        database = new Database(temp.resolve("members.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        villages = new VillageRepository(database);
        members = new MemberRepository(database);
        first = villages.createVillage("Erstdorf", owner, region(), 4, 20, false, 21);
        second = villages.createVillage("Zweitdorf", otherOwner,
                new ClaimRegion(first.region().world(), 300, 64, 0, 48), 4, 20, false, 21);
    }

    @AfterEach
    void close() throws Exception {
        database.close();
    }

    @Test
    void acceptanceIsAtomicAndSurvivesReopen() throws Exception {
        MemberInvitation invitation = members.invite(first.id(), target, owner, Role.BUERGER, 1_000L);
        assertEquals(1, members.pendingForPlayer(target).size());
        MemberInvitation accepted = members.accept(invitation.id(), target, 2_000L);
        assertEquals(MemberInvitation.Status.ACCEPTED, accepted.status());
        assertEquals(2_000L, accepted.decidedAt());
        assertEquals(Role.BUERGER, role(first.id(), target));
        assertThrows(IllegalStateException.class, () -> members.accept(invitation.id(), target, 2_100L));
        assertEquals(Role.BUERGER, role(first.id(), target));

        database.close();
        database = new Database(temp.resolve("members.db"));
        villages = new VillageRepository(database);
        members = new MemberRepository(database);
        assertEquals(Role.BUERGER, role(first.id(), target));
        assertEquals(MemberInvitation.Status.ACCEPTED, members.byId(invitation.id()).orElseThrow().status());
        assertTrue(members.pendingForPlayer(target).isEmpty());
    }

    @Test
    void duplicateSelfWrongTargetAndDeclineAreSafe() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> members.invite(first.id(), owner, owner, Role.BUERGER, 1_000L));
        MemberInvitation invitation = members.invite(first.id(), target, owner, Role.BUERGER, 1_000L);
        assertThrows(IllegalStateException.class, () -> members.invite(first.id(), target, owner, Role.BUERGER, 1_100L));
        assertThrows(IllegalArgumentException.class,
                () -> members.decline(invitation.id(), UUID.randomUUID(), 1_200L));
        assertEquals(MemberInvitation.Status.DECLINED, members.decline(invitation.id(), target, 1_300L).status());
        assertThrows(IllegalStateException.class, () -> members.accept(invitation.id(), target, 1_400L));
        assertNull(role(first.id(), target));
        assertTrue(members.pendingForVillage(first.id()).isEmpty());
    }

    @Test
    void revokeIsPendingOnlyAndVillageScoped() throws Exception {
        MemberInvitation invitation = members.invite(first.id(), target, owner, Role.ASYL, 1_000L);
        assertThrows(IllegalArgumentException.class, () -> members.revoke(invitation.id(), second.id(), 1_100L));
        assertEquals(MemberInvitation.Status.PENDING, members.byId(invitation.id()).orElseThrow().status());
        assertEquals(MemberInvitation.Status.REVOKED, members.revoke(invitation.id(), first.id(), 1_200L).status());
        assertThrows(IllegalStateException.class, () -> members.revoke(invitation.id(), first.id(), 1_300L));
        assertThrows(IllegalStateException.class, () -> members.accept(invitation.id(), target, 1_400L));
    }

    @Test
    void secondMainAcceptanceFailsWithoutChangingPendingInvitation() throws Exception {
        long firstInvitation = members.invite(first.id(), target, owner, Role.BUERGER, 1_000L).id();
        long secondInvitation = members.invite(second.id(), target, otherOwner, Role.BUERGER, 1_100L).id();
        members.accept(firstInvitation, target, 2_000L);
        assertThrows(IllegalStateException.class, () -> members.accept(secondInvitation, target, 2_100L));
        assertEquals(Role.BUERGER, role(first.id(), target));
        assertNull(role(second.id(), target));
        assertEquals(MemberInvitation.Status.PENDING, members.byId(secondInvitation).orElseThrow().status());
    }

    @Test
    void rolesAndAsylRespectMainMembership() throws Exception {
        long mainInvitation = members.invite(first.id(), target, owner, Role.BUERGER, 1_000L).id();
        long guestInvitation = members.invite(second.id(), target, otherOwner, Role.ASYL, 1_100L).id();
        members.accept(mainInvitation, target, 2_000L);
        members.accept(guestInvitation, target, 2_100L);
        assertThrows(IllegalStateException.class, () -> members.changeRole(second.id(), target, Role.GEFOLGSMANN));
        assertEquals(Role.GEFOLGSMANN, members.changeRole(first.id(), target, Role.GEFOLGSMANN));
        assertEquals(2_000L, joinedAt(first.id(), target));
        assertEquals(Role.ASYL, members.changeRole(first.id(), target, Role.ASYL));
        assertEquals(Role.GEFOLGSMANN, members.changeRole(second.id(), target, Role.GEFOLGSMANN));
        assertThrows(IllegalArgumentException.class, () -> members.changeRole(first.id(), target, Role.LANDHERR));
        assertThrows(IllegalArgumentException.class, () -> members.remove(first.id(), owner));
    }

    @Test
    void removalPreservesLegacyOwnershipAndStorage() throws Exception {
        LegacyRepository legacy = new LegacyRepository(database);
        legacy.register("Privatbesitz", target, first.region().world(), 1, 60, 1, 5, 70, 5, owner);
        OwnershipRepository ownership = new OwnershipRepository(database);
        ownership.recordPlacements(List.of(new OwnershipRepository.BlockPosition(first.region().world(), 3, 64, 3)), target);
        StorageRepository storage = new StorageRepository(database);
        storage.deposit(first.id(), target, ResourceType.HOLZ, 64, 1_728);
        long invitation = members.invite(first.id(), target, owner, Role.BUERGER, 1_000L).id();
        members.accept(invitation, target, 2_000L);

        assertEquals(Role.BUERGER, members.remove(first.id(), target));
        assertNull(role(first.id(), target));
        assertEquals(1, legacy.findAll().size());
        assertEquals(64, storage.balances(first.id()).get(ResourceType.HOLZ));
        assertEquals(1, ownershipCount());
    }

    private ClaimRegion region() {
        return new ClaimRegion(UUID.randomUUID(), 0, 64, 0, 48);
    }

    private Role role(long villageId, UUID playerId) throws Exception {
        return villages.findAllMembers().getOrDefault(villageId, java.util.Map.of()).get(playerId);
    }

    private long joinedAt(long villageId, UUID playerId) throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT joined_at FROM members WHERE village_id=? AND player_uuid=?")) {
                statement.setLong(1, villageId);
                statement.setString(2, playerId.toString());
                var result = statement.executeQuery();
                assertTrue(result.next());
                return result.getLong(1);
            }
        });
    }

    private int ownershipCount() throws Exception {
        return database.read(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM block_ownership")) {
                var result = statement.executeQuery();
                result.next();
                return result.getInt(1);
            }
        });
    }
}
