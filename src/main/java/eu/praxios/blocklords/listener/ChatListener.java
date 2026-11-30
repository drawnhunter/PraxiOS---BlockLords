package eu.praxios.blocklords.listener;

import eu.praxios.blocklords.config.BlockLordsConfig;
import eu.praxios.blocklords.service.ChatPreferenceService;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.function.Supplier;

public final class ChatListener implements Listener {
    private final Supplier<BlockLordsConfig> config;
    private final ChatPreferenceService chat;

    public ChatListener(Supplier<BlockLordsConfig> config, ChatPreferenceService chat) {
        this.config = config;
        this.chat = chat;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        ChatRenderer previous = event.renderer();
        event.renderer((player, displayName, message, viewer) ->
                render(player, previous.render(player, displayName, message, viewer)));
    }

    Component render(Player player, Component original) {
        if (!config.get().chatPrefixEnabled()) return original;
        return chat.context(player.getUniqueId())
                .map(context -> renderWithPrefix(context, original))
                .orElse(original);
    }

    private Component renderWithPrefix(ChatPreferenceService.ChatContext context, Component original) {
        return Component.empty().append(prefix(context)).append(original.colorIfAbsent(NamedTextColor.WHITE));
    }

    private Component prefix(ChatPreferenceService.ChatContext context) {
        NamedTextColor roleColor = switch (context.role()) {
            case LANDHERR -> NamedTextColor.GOLD;
            case GEFOLGSMANN -> NamedTextColor.AQUA;
            case BUERGER -> NamedTextColor.GREEN;
            case ASYL -> NamedTextColor.GRAY;
        };
        return Component.text("[", NamedTextColor.DARK_GRAY)
                .append(Component.text(context.village().name(), NamedTextColor.LIGHT_PURPLE))
                .append(Component.text("][", NamedTextColor.DARK_GRAY))
                .append(Component.text(context.role().displayName(), roleColor))
                .append(Component.text("] ", NamedTextColor.DARK_GRAY));
    }
}
