package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.FontRuns;

/** A name with a DragonAPI font key inside text the game draws. */
class FontKeyPiecesTest {
    private static final String KEY = "\uFFFC\u0203";

    @Test
    void textWithoutAKeyIsLeftAlone() {
        assertNull(FontKeyPieces.of(Component.literal("Stone").getVisualOrderText()));
    }

    @Test
    void theNameKeepsItsFontInsideAStyledLine() {
        Component name = LegacyText.literal(KEY + "Crystal");
        assertEquals("Crystal", name.getString());
        // over the hotbar: an empty component, the name appended, coloured by rarity; then something of another mod behind it
        Component line = Component.empty().append(name).withStyle(ChatFormatting.AQUA).append(" x3");
        assertNotNull(LegacyText.fontKeyText(line));
        List<FontKeyPieces> pieces = FontKeyPieces.of(line.getVisualOrderText());
        assertEquals(2, pieces.size());
        assertEquals(KEY, pieces.get(0).key());
        assertEquals(List.of(new FontRuns.Run(KEY + "\u00a7r\u00a7bCrystal", null)), pieces.get(0).runs());
        assertNull(pieces.get(1).key());
        assertEquals("\u00a7r\u00a7b x3", FontRuns.text(pieces.get(1).text()));
    }

    @Test
    void aColourOfItsOwnKeepsTheKey() {
        Component title = LegacyText.literal(KEY + "Crystal").copy().withStyle(s -> s.withColor(0x123456));
        assertEquals(List.of(new FontRuns.Run(KEY + "\u00a7rCrystal", 0x123456)), FontKeyPieces.of(title.getVisualOrderText()).get(0).runs());
    }
}
