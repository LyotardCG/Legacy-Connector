package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PrivateUseColorsTest {
    private static String triple(int r, int g, int b) {
        return "" + (char) (0xE700 + r) + (char) (0xE700 + g) + (char) (0xE700 + b);
    }

    @Test
    void tripleBecomesAColourAndLeavesNoBoxes() {
        String text = triple(255, 128, 0) + "Holy";
        assertTrue(PrivateUseColors.has(text));
        var c = PrivateUseColors.decode(text);
        assertEquals("Holy", c.getString());
        assertEquals(0xFF8000, c.getSiblings().get(0).getStyle().getColor().getValue());
    }

    @Test
    void sectionCodesStillWorkAndPlainTextIsUntouched() {
        assertFalse(PrivateUseColors.has("plain \u00a7a text"));
        assertEquals("a b", PrivateUseColors.decode("a \u00a7cb").getString());
    }
}
