package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.ChunkKey;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class ChunkBorderService {
    private static final double[] HEIGHT_OFFSETS = {0.25, 1.0, 1.75};
    private final JavaPlugin plugin;
    private final VillageService villages;
    private final Supplier<BlockLordsConfig> config;
    private final Set<UUID> hidden = new HashSet<>();
    private BukkitTask task;

    public ChunkBorderService(JavaPlugin plugin, VillageService villages, Supplier<BlockLordsConfig> config) {
        this.plugin = plugin;
        this.villages = villages;
        this.config = config;
    }

    public void start() {
        stop();
        if (!config.get().chunkBordersEnabled()) return;
        long period = config.get().chunkBorderRefreshTicks();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, (Runnable) this::render, period, period);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public boolean toggle(Player player) {
        if (hidden.remove(player.getUniqueId())) return true;
        hidden.add(player.getUniqueId());
        return false;
    }

    public boolean enabledFor(Player player) {
        return config.get().chunkBordersEnabled() && !hidden.contains(player.getUniqueId());
    }

    public void render() {
        if (!config.get().chunkBordersEnabled()) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) render(player);
    }

    public void render(Player player) {
        if (!player.isOnline() || !enabledFor(player)) return;
        Location location = player.getLocation();
        if (location.getWorld() == null) return;
        double viewDistance = config.get().chunkBorderViewDistance();
        double viewDistanceSquared = viewDistance * viewDistance;
        int budget = config.get().chunkBorderMaxParticles();
        var segments = ChunkBorderGeometry.nearby(ChunkKey.at(location), location.getX(), location.getZ(), viewDistance,
                villages::villageId);
        Particle.DustOptions dust = new Particle.DustOptions(Color.RED, 0.85f);
        int emitted = 0;
        for (var segment : segments) {
            int length = Math.max(segment.x2() - segment.x1(), segment.z2() - segment.z1());
            for (int step = 0; step <= length; step++) {
                double x = segment.x1() == segment.x2() ? segment.x1() : segment.x1() + step;
                double z = segment.z1() == segment.z2() ? segment.z1() : segment.z1() + step;
                double dx = location.getX() - x;
                double dz = location.getZ() - z;
                if (dx * dx + dz * dz > viewDistanceSquared) continue;
                for (double height : HEIGHT_OFFSETS) {
                    if (emitted >= budget) return;
                    player.spawnParticle(Particle.DUST, x, location.getY() + height, z,
                            1, 0.0, 0.0, 0.0, 0.0, dust);
                    emitted++;
                }
            }
        }
    }
}
