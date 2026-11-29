package eu.praxios.blocklords.command;

import eu.praxios.blocklords.service.ChatPreferenceService;
import eu.praxios.blocklords.ui.UiService;
import eu.praxios.blocklords.util.Msg;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ChatCommand {
    private final ChatPreferenceService chat;
    private final UiService ui;

    public ChatCommand(ChatPreferenceService chat, UiService ui) {
        this.chat = chat;
        this.ui = ui;
    }

    public void handle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            Msg.error(sender, "Diese Aktion benötigt einen Spieler.");
            return;
        }
        if (args.length < 2) {
            ui.openChatPreferences(player);
            return;
        }
        if (args[1].equalsIgnoreCase("auto")) {
            chat.reset(player, () -> { });
            return;
        }
        try {
            chat.select(player, Long.parseLong(args[1]), () -> { });
        } catch (NumberFormatException exception) {
            Msg.error(player, "Verwendung: /bl chat [Dorf-ID|auto]");
        }
    }
}
