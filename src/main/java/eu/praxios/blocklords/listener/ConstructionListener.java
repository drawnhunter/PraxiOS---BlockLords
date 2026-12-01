package eu.praxios.blocklords.listener;

import eu.praxios.blocklords.service.ActiveConstructionService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public final class ConstructionListener implements Listener {
    private final ActiveConstructionService construction;

    public ConstructionListener(ActiveConstructionService construction) {
        this.construction = construction;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        construction.handlePlace(event);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        construction.handleBreak(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!construction.isHammer(event.getItem())) return;
        event.setCancelled(true);
        construction.useHammer(event.getPlayer(), event.getItem(), event.getClickedBlock());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractEntity(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        org.bukkit.inventory.ItemStack item = event.getPlayer().getInventory().getItem(event.getHand());
        if (!construction.isHammer(item)) return;
        event.setCancelled(true);
        construction.useHammer(event.getPlayer(), item, event.getRightClicked());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (construction.hammerRecipe().containsHammer(event.getInventory().getMatrix())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFurnaceBurn(FurnaceBurnEvent event) {
        if (construction.isHammer(event.getFuel())) event.setCancelled(true);
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        construction.onChunkLoad(event.getChunk());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        construction.onChunkUnload(event.getChunk());
    }
}
