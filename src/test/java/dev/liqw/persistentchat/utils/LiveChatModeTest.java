package dev.liqw.persistentchat.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LiveChatModeTest {
    @Test
    void keepsNormalDeliveryOutsideThePublicBroadcastEvenAfterAnException() {
        var sender = new String("same sender and content");
        var other = new String(sender);
        assertFalse(LiveChatMode.matches(sender));
        assertThrows(IllegalStateException.class, () ->
                LiveChatMode.withMessage(sender, () -> {
                    assertTrue(LiveChatMode.matches(sender));
                    assertFalse(LiveChatMode.matches(other));
                    throw new IllegalStateException();
                }));
        assertFalse(LiveChatMode.matches(sender));
    }

    @Test
    void requiresExplicitOptInOnAnOfflineServer() {
        assertFalse(LiveChatMode.enabled(null, false));
        assertFalse(LiveChatMode.enabled("false", false));
        assertFalse(LiveChatMode.enabled("true", true));
        assertTrue(LiveChatMode.enabled("true", false));
    }
}
