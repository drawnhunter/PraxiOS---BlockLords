package eu.praxios.blocklords.command;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockLordsCommandTest {
    private PlayerMock player;
    private BlockLordsCommand command;

    @BeforeEach
    void setup() {
        MockBukkit.mock();
        player = MockBukkit.getMock().addPlayer();
        command = new BlockLordsCommand(null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null);
    }

    @AfterEach
    void close() {
        MockBukkit.unmock();
    }

    @Test
    void memberAndChatSubcommandsAreAvailable() {
        List<String> suggestions = command.onTabComplete(player, null, "bl", new String[]{""});
        assertTrue(suggestions.containsAll(List.of("members", "invitations", "invite", "accept", "decline",
                "role", "remove", "leave", "chat", "claim", "plot", "border")));
        assertFalse(suggestions.contains("map"));
    }

    @Test
    void roleSuggestionsIgnorePrefixCase() {
        assertEquals(List.of("BURGER", "BUERGER"),
                command.onTabComplete(player, null, "bl", new String[]{"invite", "Ziel", "b"}));
        assertEquals(List.of("GEFOLGSMANN"),
                command.onTabComplete(player, null, "bl", new String[]{"role", "1", "Ziel", "ge"}));
    }

    @Test
    void chatAndMemberConfirmationsAreAvailable() {
        assertEquals(List.of("auto"), command.onTabComplete(player, null, "bl", new String[]{"chat", "a"}));
        assertEquals(List.of("confirm"), command.onTabComplete(player, null, "bl",
                new String[]{"role", "1", "Ziel", "BUERGER", "c"}));
        assertEquals(List.of("confirm"), command.onTabComplete(player, null, "bl",
                new String[]{"remove", "1", "Ziel", "c"}));
        assertEquals(List.of("confirm"), command.onTabComplete(player, null, "bl",
                new String[]{"leave", "1", "c"}));
    }

    @Test
    void economySubcommandsAndValuesAreAvailable() {
        assertEquals(List.of("fund"), command.onTabComplete(player, null, "bl", new String[]{"build", "F"}));
        assertEquals(List.of("RATHAUS"), command.onTabComplete(player, null, "bl",
                new String[]{"build", "preview", "rath"}));
        assertEquals(List.of("withdraw"), command.onTabComplete(player, null, "bl", new String[]{"storage", "w"}));
        assertEquals(List.of("HOLZ"), command.onTabComplete(player, null, "bl",
                new String[]{"storage", "withdraw", "h"}));
        assertEquals(List.of("assign"), command.onTabComplete(player, null, "bl", new String[]{"workers", "a"}));
        assertEquals(List.of("start"), command.onTabComplete(player, null, "bl", new String[]{"research", "s"}));
        assertEquals(List.of("hammer"), command.onTabComplete(player, null, "bl", new String[]{"build", "ham"}));
        assertEquals(List.of("auto"), command.onTabComplete(player, null, "bl", new String[]{"build", "au"}));
        assertEquals(List.of("builder"), command.onTabComplete(player, null, "bl", new String[]{"build", "bu"}));
        assertEquals(List.of("off"), command.onTabComplete(player, null, "bl", new String[]{"build", "builder", "o"}));
        assertEquals(List.of("true", "false"), command.onTabComplete(player, null, "bl",
                new String[]{"build", "auto", "1", ""}));
        assertEquals(List.of("pause"), command.onTabComplete(player, null, "bl", new String[]{"build", "pa"}));
    }

    @Test
    void faweSuggestionRequiresPermission() {
        assertTrue(command.onTabComplete(player, null, "bl", new String[]{"build", "fa"}).isEmpty());
        player.addAttachment(MockBukkit.createMockPlugin(), "blocklords.fawe", true);
        assertEquals(List.of("fawe"), command.onTabComplete(player, null, "bl", new String[]{"build", "fa"}));
    }

    @Test
    void adminValuesRequirePermissionAndSupportDepth() {
        assertTrue(command.onTabComplete(player, null, "bl", new String[]{"admin", "selftest", ""}).isEmpty());
        player.addAttachment(MockBukkit.createMockPlugin(), "blocklords.admin", true);

        assertEquals(List.of("WOHNHAUS", "WOHNHAUS_II"),
                command.onTabComplete(player, null, "bl", new String[]{"admin", "selftest", "wohn"}));
        assertEquals(List.of("confirm"), command.onTabComplete(player, null, "bl",
                new String[]{"admin", "disband", "1", "c"}));
        assertTrue(command.onTabComplete(player, null, "bl", new String[]{"build", "preview", "RATHAUS", "extra"}).isEmpty());
    }
}
