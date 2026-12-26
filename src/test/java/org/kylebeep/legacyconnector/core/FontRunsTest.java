package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** Tooltip text on its way to a legacy font renderer, and back from a legacy tooltip handler. */
class FontRunsTest {
    @Test
    void aColourWithoutACodeIsARunOfItsOwn() {
        String colour = PrivateUseColors.encode(0xFF8000);
        assertEquals("\uE7FF\uE780\uE700", colour);
        Component line = PrivateUseColors.decode("Head: " + colour + "Cobalt\u00a7r!").copy().withStyle(ChatFormatting.GRAY);
        assertEquals(List.of(new FontRuns.Run("\u00a7r\u00a77Head: ", null), new FontRuns.Run("\u00a7rCobalt", 0xFF8000), new FontRuns.Run("\u00a7r\u00a77!", null)),
                FontRuns.of(line.getVisualOrderText()));
        assertEquals("\u00a7r\u00a77Head: \u00a7rCobalt\u00a7r\u00a77!", FontRuns.text(line.getVisualOrderText()), "measured as one string");
    }

    @Test
    void theRunKeepsTheAlphaOfTheText() {
        assertEquals(0x80FF8000, new FontRuns.Run("a", 0xFF8000).color(0x80FFFFFF));
        assertEquals(0x80FFFFFF, new FontRuns.Run("a", null).color(0x80FFFFFF));
    }

    @Test
    void anInsertedLineLeavesTheOthersAsTheyWere() {
        Component name = Component.literal("Pickaxe").withStyle(ChatFormatting.AQUA), level = PrivateUseColors.decode(PrivateUseColors.encode(0x123456) + "Cobalt");
        var before = List.of("Pickaxe", "Cobalt");
        var out = TooltipLines.merge(List.of(name, level), before, List.of("Pickaxe", "Added", "Cobalt"), Component::literal);
        assertSame(name, out.get(0));
        assertEquals(ChatFormatting.GRAY.getColor(), out.get(1).getStyle().getColor().getValue());
        assertSame(level, out.get(2));
        var renamed = TooltipLines.merge(List.of(name, level), before, List.of("Pickaxe (old)", "Cobalt"), Component::literal);
        assertEquals("Pickaxe (old)", renamed.get(0).getString());
        assertEquals(ChatFormatting.AQUA.getColor(), renamed.get(0).getStyle().getColor().getValue());
    }
}
