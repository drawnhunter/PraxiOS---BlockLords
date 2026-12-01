package eu.praxios.blocklords.service;

import eu.praxios.blocklords.model.BuildSite;
import eu.praxios.blocklords.model.ResourceType;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

public final class ConstructionMaterialService {
    private final AuditService audit;

    public ConstructionMaterialService(AuditService audit) {
        this.audit = audit;
    }

    public void reconcile(Player player, BuildSite site, Chest chest, Map<ResourceType, Integer> baseline,
                          int autoBuilt, int totalBlocks) {
        reconcile(player.getUniqueId(), player.getName(), site, chest, baseline, autoBuilt, totalBlocks);
    }

    public void reconcileBuilder(UUID builder, BuildSite site, Chest chest, Map<ResourceType, Integer> baseline,
                                 int autoBuilt, int totalBlocks) {
        reconcile(builder, "Builder " + builder, site, chest, baseline, autoBuilt, totalBlocks);
    }

    private void reconcile(UUID actorId, String actorName, BuildSite site, Chest chest, Map<ResourceType, Integer> baseline,
                           int autoBuilt, int totalBlocks) {
        if (chest == null || totalBlocks <= 0) return;
        Map<ResourceType, Integer> removed = new EnumMap<>(ResourceType.class);
        Map<ResourceType, Integer> refunded = new EnumMap<>(ResourceType.class);
        for (ResourceType resource : ResourceType.values()) {
            int baselineAmount = baseline.getOrDefault(resource, 0);
            int required = site.required().getOrDefault(resource, 0);
            if (baselineAmount == 0 && required == 0) continue;
            int expected = Math.max(0, baselineAmount - automaticCost(required, autoBuilt, totalBlocks));
            int difference = count(chest, resource) - expected;
            if (difference > 0) {
                remove(chest, resource, difference);
                removed.put(resource, difference);
            } else if (difference < 0) {
                add(chest, resource, -difference);
                refunded.put(resource, -difference);
            }
        }
        if (!removed.isEmpty() || !refunded.isEmpty()) {
            audit.log(actorId, actorName, "CONSTRUCTION_MATERIAL_RECONCILE", "Baustelle #" + site.id()
                    + " entnommen=" + removed + " zurückgegeben=" + refunded);
        }
    }

    public boolean supportsNextAutomaticBlock(BuildSite site, Chest chest, Map<ResourceType, Integer> baseline,
                                              int autoBuilt, int totalBlocks) {
        if (chest == null) return false;
        for (ResourceType resource : site.required().keySet()) {
            int baselineAmount = baseline.getOrDefault(resource, 0);
            int expected = Math.max(0, baselineAmount - automaticCost(site.required().get(resource), autoBuilt + 1, totalBlocks));
            if (count(chest, resource) < expected) return false;
        }
        return true;
    }

    public static int automaticCost(int required, int autoBuilt, int totalBlocks) {
        if (totalBlocks <= 0) return 0;
        long bounded = Math.max(0, Math.min(autoBuilt, totalBlocks));
        return (int) (required * bounded / totalBlocks);
    }

    private int count(Chest chest, ResourceType resource) {
        int count = 0;
        for (ItemStack item : chest.getInventory().getContents()) {
            if (item != null && resource.accepts(item.getType())) count += item.getAmount();
        }
        return count;
    }

    private void remove(Chest chest, ResourceType resource, int amount) {
        int remaining = amount;
        for (ItemStack item : chest.getInventory().getContents()) {
            if (item == null || !resource.accepts(item.getType())) continue;
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
            if (item.getAmount() <= 0) item.setAmount(0);
            if (remaining <= 0) return;
        }
        if (remaining > 0) throw new IllegalStateException("Kistenbestand konnte nicht abgeglichen werden: " + resource);
    }

    private void add(Chest chest, ResourceType resource, int amount) {
        int remaining = amount;
        while (remaining > 0) {
            int stack = Math.min(64, remaining);
            Map<Integer, ItemStack> left = chest.getInventory().addItem(new ItemStack(resource.canonicalItem(), stack));
            left.values().forEach(item -> chest.getWorld().dropItemNaturally(chest.getLocation(), item));
            remaining -= stack;
        }
    }
}
