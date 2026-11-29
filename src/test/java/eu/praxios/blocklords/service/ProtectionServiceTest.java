package eu.praxios.blocklords.service;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ProtectionServiceTest {
    @TempDir Path temp;
    private ServerMock server;
    private TaskRunner tasks;
    private Database database;
    private VillageService villages;
    private ProtectionService protection;
    private Player owner;
    private Player citizen;
    private Player follower;
    private Player guest;
    private Player outsider;
    private Location inside;
    private Location outside;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("protection.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        World world = server.addSimpleWorld("world");
        owner = server.addPlayer();
        citizen = server.addPlayer();
        follower = server.addPlayer();
        guest = server.addPlayer();
        outsider = server.addPlayer();
        VillageRepository repository = new VillageRepository(database);
        Village village = repository.createVillage("Schutzdorf", owner.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 10), 4, 20, false, 21);
        join(village, citizen, Role.BUERGER);
        join(village, follower, Role.GEFOLGSMANN);
        join(village, guest, Role.ASYL);
        villages = new VillageService(repository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        protection = new ProtectionService(villages, null);
        inside = new Location(world, 1, 64, 1);
        outside = new Location(world, 200, 64, 200);
    }

    @AfterEach
    void close() throws Exception {
        tasks.close();
        database.close();
        MockBukkit.unmock();
    }

    @Test
    void citizensAndFollowersBuildWhileContainersStayRestricted() {
        for (Player player : new Player[]{owner, citizen, follower}) {
            assertTrue(protection.canBuild(player, inside));
            assertTrue(protection.canInteract(player, inside));
        }
        for (Player player : new Player[]{guest, outsider}) {
            assertFalse(protection.canBuild(player, inside));
            assertFalse(protection.canInteract(player, inside));
        }
        assertTrue(protection.canOpenContainer(owner, inside));
        assertFalse(protection.canOpenContainer(citizen, inside));
        assertFalse(protection.canOpenContainer(follower, inside));
        assertTrue(protection.canManageVillageObjects(owner, inside));
        assertFalse(protection.canManageVillageObjects(citizen, inside));
        assertFalse(protection.canManageVillageObjects(follower, inside));
        assertTrue(protection.canBuild(outsider, outside));
        assertTrue(protection.canInteract(guest, outside));
        assertTrue(protection.canOpenContainer(outsider, outside));
    }

    @Test
    void legacyOwnershipOverridesVillageMembership() throws Exception {
        new LegacyRepository(database).register("Altparzelle", guest.getUniqueId(), inside.getWorld().getUID(),
                0, 60, 0, 5, 70, 5, owner.getUniqueId());
        villages.loadInitial();

        assertTrue(protection.canBuild(guest, inside));
        assertTrue(protection.canInteract(guest, inside));
        assertFalse(protection.canBuild(citizen, inside));
        assertFalse(protection.canBuild(follower, inside));
        assertFalse(protection.canBuild(owner, inside));
        assertFalse(protection.canManageVillageObjects(citizen, inside));
    }

    @Test
    void zoneBoundariesRemainUnchanged() {
        assertTrue(protection.isProtected(inside));
        assertFalse(protection.isProtected(outside));
        assertTrue(protection.sameZone(inside, new Location(inside.getWorld(), 5, 70, 5)));
        assertFalse(protection.sameZone(inside, outside));
    }

    private void join(Village village, Player player, Role role) throws Exception {
        database.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO members(village_id, player_uuid, role, joined_at) VALUES (?, ?, ?, 1)")) {
                statement.setLong(1, village.id());
                statement.setString(2, player.getUniqueId().toString());
                statement.setString(3, role.name());
                statement.executeUpdate();
            }
            return null;
        });
    }
}
