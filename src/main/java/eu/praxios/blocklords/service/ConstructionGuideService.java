package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.BlockLink;
import eu.praxios.blocklords.model.ConstructionBlock;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class ConstructionGuideService {
    private final Supplier<BlockLordsConfig> config;
    private final NamespacedKey siteKey;
    private final Map<Long, Map<BlockLink, GuideEntry>> guides = new HashMap<>();

    public ConstructionGuideService(JavaPlugin plugin, Supplier<BlockLordsConfig> config) {
        this.config = config;
        this.siteKey = new NamespacedKey(plugin, "construction_guide");
    }

    public void show(long siteId, List<ConstructionBlock> blocks) {
        clear(siteId);
        if (!config.get().constructionGuideEnabled()) return;
        for (ConstructionBlock block : blocks) {
            if (block.state() != ConstructionBlock.State.BUILT) spawn(siteId, block);
        }
    }

    public void remove(long siteId, BlockLink position) {
        Map<BlockLink, GuideEntry> siteGuides = guides.get(siteId);
        if (siteGuides == null) return;
        GuideEntry entry = siteGuides.remove(position);
        if (entry != null && Bukkit.getEntity(entry.entityId()) != null) Bukkit.getEntity(entry.entityId()).remove();
        if (siteGuides.isEmpty()) guides.remove(siteId);
    }

    public void clear(long siteId) {
        Map<BlockLink, GuideEntry> siteGuides = guides.remove(siteId);
        if (siteGuides == null) return;
        siteGuides.values().forEach(entry -> {
            if (Bukkit.getEntity(entry.entityId()) != null) Bukkit.getEntity(entry.entityId()).remove();
        });
    }

    public void clearAll() {
        List.copyOf(guides.keySet()).forEach(this::clear);
    }

    public void onChunkLoad(Chunk chunk) {
        guides.forEach((siteId, siteGuides) -> siteGuides.values().stream()
                .filter(entry -> sameChunk(entry.block().link(), chunk))
                .map(GuideEntry::block).toList()
                .forEach(block -> spawn(siteId, block)));
    }

    public void onChunkUnload(Chunk chunk) {
        guides.values().forEach(siteGuides -> siteGuides.replaceAll((link, entry) -> {
            if (!sameChunk(link, chunk)) return entry;
            if (entry.entityId() != null && Bukkit.getEntity(entry.entityId()) != null) {
                Bukkit.getEntity(entry.entityId()).remove();
            }
            return new GuideEntry(null, entry.block());
        }));
    }

    public int count(long siteId) {
        return guides.getOrDefault(siteId, Map.of()).size();
    }

    public Long siteId(org.bukkit.entity.Entity entity) {
        if (entity == null) return null;
        String value = entity.getPersistentDataContainer().get(siteKey, PersistentDataType.STRING);
        if (value == null) return null;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private boolean sameChunk(BlockLink link, Chunk chunk) {
        return link.world().equals(chunk.getWorld().getUID())
                && (link.x() >> 4) == chunk.getX() && (link.z() >> 4) == chunk.getZ();
    }

    private void spawn(long siteId, ConstructionBlock block) {
        World world = Bukkit.getWorld(block.link().world());
        if (world == null || !world.isChunkLoaded(block.link().x() >> 4, block.link().z() >> 4)) return;
        Map<BlockLink, GuideEntry> siteGuides = guides.computeIfAbsent(siteId, ignored -> new HashMap<>());
        GuideEntry existing = siteGuides.get(block.link());
        if (existing != null && existing.entityId() != null
                && Bukkit.getEntity(existing.entityId()) instanceof BlockDisplay display && display.isValid()) return;
        Location location = new Location(world, block.link().x(), block.link().y(), block.link().z());
        BlockDisplay display = world.spawn(location, BlockDisplay.class, spawned -> {
            spawned.setBlock(block.data());
            spawned.setBrightness(new Display.Brightness(15, 15));
            spawned.setGlowing(true);
            spawned.setGlowColorOverride(Color.ORANGE);
            spawned.setInvulnerable(true);
            spawned.setGravity(false);
            spawned.setPersistent(false);
            spawned.getPersistentDataContainer().set(siteKey, PersistentDataType.STRING, Long.toString(siteId));
        });
        siteGuides.put(block.link(), new GuideEntry(display.getUniqueId(), block));
    }

    private record GuideEntry(UUID entityId, ConstructionBlock block) {
    }
}
