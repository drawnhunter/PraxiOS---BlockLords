package eu.praxios.blocklords.command;

import eu.praxios.blocklords.model.ChunkKey;
import eu.praxios.blocklords.model.Village;
import eu.praxios.blocklords.service.ChunkClaimService;
import eu.praxios.blocklords.service.VillageService;
import eu.praxios.blocklords.ui.ChunkMapUiService;
import eu.praxios.blocklords.ui.UiService;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ClaimCommand {
    private final ChunkClaimService claims;
    private final VillageService villages;
    private final ChunkMapUiService map;

    public ClaimCommand(ChunkClaimService claims, VillageService villages, UiService ui) {
        this.claims = claims;
        this.villages = villages;
        this.map = new ChunkMapUiService(claims, villages, ui);
    }

    public void handle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.error(sender, "Diese Aktion benötigt einen Spieler.");
            return;
        }
        Village village = villages.at(player.getLocation()).orElseGet(() -> villages.owned(player.getUniqueId())
                .stream().findFirst().orElse(null));
        if (village == null) {
            Msg.error(player, "Du befindest dich in keinem BlockLords-Dorf und besitzt keines.");
            return;
        }
        if (args[0].equalsIgnoreCase("map")) {
            map.open(player, village);
            return;
        }
        if (args.length > 1 && !args[1].equalsIgnoreCase("confirm")) {
            Msg.error(player, "Verwendung: /bl claim [confirm] oder /bl map");
            return;
        }
        claims.claim(player, village, ChunkKey.at(player.getLocation()),
                args.length > 1 && args[1].equalsIgnoreCase("confirm"), () -> { });
    }
}
