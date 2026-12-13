package legacyconnector.v1_7_10.com.mojang.realmsclient.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChatFormatting1710Test {
    @Test
    void constantsConcatenateToSectionSignCodes() {
        assertEquals("\u00a7cWarning", ChatFormatting.RED + "Warning");
        assertEquals("\u00a7r", ChatFormatting.RESET.toString());
        assertEquals("\u00a7o", ChatFormatting.ITALIC.toString());
    }

    @Test
    void stripsCodesAndClassifies() {
        assertEquals("plain", ChatFormatting.stripFormatting("\u00a7a\u00a7lpl\u00a7rain"));
        assertEquals(ChatFormatting.GREEN, ChatFormatting.getByChar('A'));
        assertTrue(ChatFormatting.AQUA.isColor());
        assertFalse(ChatFormatting.BOLD.isColor());
        assertFalse(ChatFormatting.RESET.isColor());
        assertEquals("dark_purple", ChatFormatting.DARK_PURPLE.getName());
    }
}
