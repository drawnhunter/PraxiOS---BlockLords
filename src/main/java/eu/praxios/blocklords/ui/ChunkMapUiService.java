package eu.praxios.blocklords.ui;

import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.PersonalPlot;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.ChunkClaimService;
import eu.praxios.blocklords.service.VillageService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class ChunkMapUiService {
    private final ChunkClaimService claims;
    private final VillageService villages;
    private final UiService ui;

    public ChunkMapUiService(ChunkClaimService claims, VillageService villages, UiService ui) {
        this.claims = claims;
        this.villages = villages;
        this.ui = ui;
    }

    public void open(Player player, Village village) {
        open(player, village, ChunkKey.at(player.getLocation()));
    }

    private void open(Player player, Village village, ChunkKey center) {
        List<UiAction> actions = new ArrayList<>();
        for (int dz = -3; dz <= 3; dz++) {
            for (int dx = -3; dx <= 3; dx++) {
                ChunkKey chunk = center.relative(dx, dz);
                Location location = new Location(player.getWorld(), chunk.minBlockX(), player.getLocation().getY(),
                        chunk.minBlockZ());
                Long owner = villages.villageId(chunk);
                PersonalPlot plot = villages.personalAt(location).orElse(null);
                boolean legacy = villages.legacyAt(location).isPresent();
                ChunkClaimService.ClaimPreview preview = claims.preview(player, village, chunk);
                Material icon;
                String name;
                List<String> lore = new ArrayList<>();
                lore.add("Chunk: " + chunk.chunkX() + "/" + chunk.chunkZ());
                Runnable action = () -> { };
                if (plot != null) {
                    icon = Material.OAK_DOOR;
                    name = "Persönliche Parzelle #" + plot.id();
                    lore.add("Status: " + plot.status());
                } else if (owner != null && owner == village.id()) {
                    icon = Material.GREEN_WOOL;
                    name = village.name() + " · beansprucht";
                    lore.add("Bereits Teil dieses Dorfes.");
                } else if (owner != null) {
                    icon = Material.RED_WOOL;
                    name = "Anderes Dorf · geschützt";
                    lore.add("Keine Zuweisung oder Beanspruchung möglich.");
                } else if (legacy) {
                    icon = Material.PURPLE_WOOL;
                    name = "Altparzelle · geschützt";
                    lore.add("Altbesitz wird nicht überschrieben.");
                } else if (preview.allowed()) {
                    icon = Material.EMERALD;
                    name = "Chunk beanspruchen";
                    lore.add("Preis: " + preview.cost() + " Smaragde");
                    lore.add("Danach: " + (preview.currentCount() + 1) + "/" + preview.limit() + " Chunks");
                    action = () -> confirm(player, village, center, chunk, preview);
                } else {
                    icon = Material.GRAY_WOOL;
                    name = "Nicht claimbar";
                    lore.add(preview.reason());
                }
                actions.add(UiAction.of(icon, name, action, lore.toArray(new String[0])));
            }
        }
        actions.add(UiAction.of(Material.ARROW, "Schließen", player::closeInventory));
        ui.openActions(player, "Chunk-Karte · " + village.name(),
                "Nur angrenzende Chunks · Bestätigung vor jeder Buchung", actions);
    }

    private void confirm(Player player, Village village, ChunkKey center, ChunkKey chunk,
                         ChunkClaimService.ClaimPreview preview) {
        ui.openActions(player, "Chunk beanspruchen", "Chunk " + chunk.chunkX() + "/" + chunk.chunkZ()
                        + " · " + preview.cost() + " Smaragde · danach " + (preview.currentCount() + 1)
                        + "/" + preview.limit(), List.of(
                UiAction.of(Material.EMERALD, "Bestätigen", () -> claims.claim(player, village, chunk, true,
                        () -> open(player, village, center))),
                UiAction.of(Material.BARRIER, "Abbrechen", () -> open(player, village, center))));
    }
}
