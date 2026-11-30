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
}
