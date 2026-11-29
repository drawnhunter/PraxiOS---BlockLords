package eu.praxios.blocklords.listener;

import eu.praxios.blocklords.database.Database;
import eu.praxios.blocklords.database.MigrationRunner;
import eu.praxios.blocklords.model.ClaimRegion;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.LegacyRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.service.ProtectionService;
import eu.praxios.blocklords.service.TaskRunner;
import eu.praxios.blocklords.service.VillageService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ProtectionListenerTest {
    @TempDir Path temp;
    private ServerMock server;
    private TaskRunner tasks;
    private Database database;
    private ProtectionListener listener;
    private Player owner;
    private Player citizen;
    private Player follower;
    private Player guest;
    private Player outsider;
    private World world;
    private Location inside;
    private Location outside;

    @BeforeEach
    void setup() throws Exception {
        server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        tasks = new TaskRunner(plugin);
        database = new Database(temp.resolve("protection-listener.db"));
        new MigrationRunner(database, Logger.getLogger("test")).migrate();
        world = server.addSimpleWorld("world");
        owner = server.addPlayer();
        citizen = server.addPlayer();
        follower = server.addPlayer();
        guest = server.addPlayer();
        outsider = server.addPlayer();
        VillageRepository repository = new VillageRepository(database);
        Village village = repository.createVillage("Eventdorf", owner.getUniqueId(),
                new ClaimRegion(world.getUID(), 0, 64, 0, 10), 4, 20, false, 21);
        join(village, citizen, Role.BUERGER);
        join(village, follower, Role.GEFOLGSMANN);
        join(village, guest, Role.ASYL);
        VillageService villages = new VillageService(repository, new LegacyRepository(database), tasks);
        villages.loadInitial();
        listener = new ProtectionListener(new ProtectionService(villages, null));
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
    void membersCanUseVanillaIronGolemInteraction() {
        IronGolem golem = world.spawn(inside, IronGolem.class);
        for (Player player : new Player[]{owner, citizen, follower}) {
            player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_INGOT));
            PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(player, golem);
            listener.onInteractEntity(event);
            assertFalse(event.isCancelled());
        }
        for (Player player : new Player[]{guest, outsider}) {
            PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(player, golem);
            listener.onInteractEntity(event);
            assertTrue(event.isCancelled());
        }
    }

    @Test
    void villagerTradingDoesNotUnlockVillagerDamage() {
        Villager villager = world.spawn(inside, Villager.class);
        PlayerInteractEntityEvent trade = new PlayerInteractEntityEvent(citizen, villager);
        listener.onInteractEntity(trade);
        assertFalse(trade.isCancelled());

        EntityDamageByEntityEvent damage = new EntityDamageByEntityEvent(citizen, villager,
                EntityDamageByEntityEvent.DamageCause.ENTITY_ATTACK, 1.0);
        listener.onEntityDamage(damage);
        assertTrue(damage.isCancelled());
        EntityDamageByEntityEvent ownerDamage = new EntityDamageByEntityEvent(owner, villager,
                EntityDamageByEntityEvent.DamageCause.ENTITY_ATTACK, 1.0);
        listener.onEntityDamage(ownerDamage);
        assertFalse(ownerDamage.isCancelled());
    }

    @Test
    void decorativeObjectsStillNeedLandlordAccess() {
        ArmorStand armorStand = world.spawn(inside, ArmorStand.class);
        PlayerInteractEntityEvent citizenEdit = new PlayerInteractEntityEvent(citizen, armorStand);
        listener.onInteractEntity(citizenEdit);
        assertTrue(citizenEdit.isCancelled());
        PlayerInteractEntityEvent ownerEdit = new PlayerInteractEntityEvent(owner, armorStand);
        listener.onInteractEntity(ownerEdit);
        assertFalse(ownerEdit.isCancelled());

        ItemFrame itemFrame = world.spawn(inside, ItemFrame.class);
        HangingBreakByEntityEvent citizenBreak = new HangingBreakByEntityEvent(itemFrame, citizen);
        listener.onHangingBreak(citizenBreak);
        assertTrue(citizenBreak.isCancelled());
        HangingBreakByEntityEvent ownerBreak = new HangingBreakByEntityEvent(itemFrame, owner);
        listener.onHangingBreak(ownerBreak);
        assertFalse(ownerBreak.isCancelled());
    }

    @Test
    void explosionsStillProtectOnlyClaimedBlocks() {
        Block claimed = world.getBlockAt(inside);
        Block wilderness = world.getBlockAt(outside);
        var event = new org.bukkit.event.block.BlockExplodeEvent(claimed, claimed.getState(),
                new ArrayList<>(List.of(claimed, wilderness)), 0.0f, org.bukkit.ExplosionResult.DESTROY);
        listener.onBlockExplode(event);
        assertEquals(List.of(wilderness), event.blockList());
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
