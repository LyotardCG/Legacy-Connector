package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import org.junit.jupiter.api.Test;

class TextFormattingNames1122Test {
    @Test
    void onlyTheLettersOfANameCount() {
        assertEquals(TextFormatting.DARK_RED, TextFormatting.getValueByName("dark red"));
        assertEquals(TextFormatting.DARK_RED, TextFormatting.getValueByName("dark_red"));
        assertEquals(TextFormatting.DARK_RED, TextFormatting.getValueByName("darkRed"));
        assertEquals(TextFormatting.BLACK, TextFormatting.getValueByName("black"));
        assertNull(TextFormatting.getValueByName("crimson"));
        assertNull(TextFormatting.getValueByName(null));
    }
}
