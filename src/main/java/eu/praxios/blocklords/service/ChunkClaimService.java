package eu.praxios.blocklords.service;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.ChunkStage;
import eu.praxios.blocklords.model.Role;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.repository.ChunkClaimRepository;
import eu.praxios.blocklords.repository.VillageRepository;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;
import java.util.function.Supplier;

public final class ChunkClaimService {
    private final JavaPlugin plugin;
    private final ChunkClaimRepository chunks;
    private final VillageRepository villages;
    private final VillageService cache;
    private final TaskRunner tasks;
    private final AuditService audit;
    private final Supplier<BlockLordsConfig> config;

    public ChunkClaimService(JavaPlugin plugin, ChunkClaimRepository chunks, VillageRepository villages,
                             VillageService cache, TaskRunner tasks, AuditService audit,
                             Supplier<BlockLordsConfig> config) {
        this.plugin = plugin;
        this.chunks = chunks;
        this.villages = villages;
        this.cache = cache;
        this.tasks = tasks;
        this.audit = audit;
        this.config = config;
    }

    public void migrateExisting() throws Exception {
        for (Village village : villages.findAll()) {
            int inserted = chunks.migrateCylinder(village, System.currentTimeMillis());
            if (inserted > 0) {
                plugin.getLogger().info("Chunk-Migration: " + village.name() + " · " + inserted + " Chunks übernommen.");
            }
        }
    }

    public ClaimPreview preview(Player actor, Village village, ChunkKey chunk) {
        int currentCount = Math.toIntExact(cache.chunkCount(village.id()));
        int limit = ChunkStage.forLevel(config.get().chunkStages(), village.level()).maxChunks();
        int cost = currentCount < limit ? ChunkStage.forNextChunk(config.get().chunkStages(), currentCount).emeraldCost() : 0;
        Long owner = cache.villageId(chunk);
        boolean landlord = cache.role(village.id(), actor.getUniqueId()) == Role.LANDHERR;
        boolean adjacent = chunk.neighbors().stream().anyMatch(neighbor -> cache.contains(village.id(),
                neighbor.world(), neighbor.minBlockX(), neighbor.minBlockZ()));
        boolean allowed = landlord && owner == null && adjacent && currentCount < limit;
        String reason;
        if (!landlord) reason = "Nur der Landherr darf neue Chunks beanspruchen.";
        else if (owner != null && owner == village.id()) reason = "Dieser Chunk gehört bereits zu deinem Dorf.";
        else if (owner != null) reason = "Dieser Chunk gehört zu einem anderen Dorf.";
        else if (!adjacent) reason = "Der neue Chunk muss an das bestehende Dorf angrenzen.";
        else if (currentCount >= limit) reason = "Das Chunk-Limit für dieses Dorf-Level ist erreicht.";
        else reason = "Bereit zur Beanspruchung.";
        return new ClaimPreview(allowed, reason, currentCount, limit, cost);
    }

    public void claim(Player actor, Village village, ChunkKey chunk, boolean confirmed, Runnable reopened) {
        ClaimPreview preview = preview(actor, village, chunk);
        if (!preview.allowed()) {
            Msg.error(actor, preview.reason());
            return;
        }
        if (!confirmed) {
            Msg.info(actor, "Chunk " + chunk.chunkX() + "/" + chunk.chunkZ() + " · " + preview.cost()
                    + " Smaragde · Bestand danach " + (preview.currentCount() + 1) + "/" + preview.limit()
                    + " · Bestätige mit /bl claim confirm");
            return;
        }
        UUID actorId = actor.getUniqueId();
        tasks.database(() -> chunks.claim(village.id(), actorId, chunk, config.get().chunkStages()), claimed -> {
            cache.refresh(() -> {
                audit.log(actor, "CHUNK_CLAIMED", "Dorf #" + village.id() + " · Chunk " + chunk.chunkX() + "/"
                        + chunk.chunkZ() + " · " + preview.cost() + " Smaragde");
                Msg.success(actor, "Chunk " + chunk.chunkX() + "/" + chunk.chunkZ() + " für '" + village.name()
                        + "' beansprucht · -" + preview.cost() + " Smaragde.");
                reopened.run();
            });
        }, error -> fail(actor, error));
    }

    private void fail(Player player, Throwable error) {
        Msg.error(player, "Chunk konnte nicht beansprucht werden: " + error.getMessage());
        plugin.getLogger().warning("Chunk konnte nicht beansprucht werden: " + error.getMessage());
    }

    public record ClaimPreview(boolean allowed, String reason, int currentCount, int limit, int cost) {
    }
}
