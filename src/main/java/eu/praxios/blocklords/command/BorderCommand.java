package eu.praxios.blocklords.command;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.service.ChunkBorderService;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.function.Supplier;

public final class BorderCommand {
    private final ChunkBorderService borders;
    private final Supplier<BlockLordsConfig> config;

    public BorderCommand(ChunkBorderService borders, Supplier<BlockLordsConfig> config) {
        this.borders = borders;
        this.config = config;
    }

    public void handle(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            Msg.error(sender, "Diese Aktion benötigt einen Spieler.");
            return;
        }
        if (!config.get().chunkBordersEnabled()) {
            Msg.error(player, "Die sichtbaren Chunk-Grenzen sind auf diesem Server deaktiviert.");
            return;
        }
        if (borders.toggle(player)) {
            Msg.success(player, "Rote Chunk-Grenzen werden in deiner Nähe wieder angezeigt. Ausblenden: /bl border");
        } else {
            Msg.info(player, "Chunk-Grenzen werden für dich ausgeblendet. Einblenden: /bl border");
        }
    }
}
