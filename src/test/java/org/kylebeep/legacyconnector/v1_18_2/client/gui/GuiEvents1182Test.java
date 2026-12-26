package org.kylebeep.legacyconnector.v1_18_2.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_18_2.client.gui.RenderGameOverlay1182.ElementType;

/** Which HUD element events are posted: those of the elements Forge 36's {@code ForgeIngameGui.render} drew. */
class GuiEvents1182Test {
    private static final EnumSet<ElementType> BARS = EnumSet.of(ElementType.HEALTH, ElementType.ARMOR, ElementType.FOOD, ElementType.HEALTHMOUNT,
            ElementType.AIR, ElementType.JUMPBAR, ElementType.EXPERIENCE, ElementType.HOTBAR);

    private static EnumSet<ElementType> drawn(boolean survival, boolean mount, boolean jump) {
        EnumSet<ElementType> out = EnumSet.copyOf(BARS);
        out.removeIf(type -> !GuiEvents1182.drawn(type, survival, mount, jump));
        return out;
    }

    @Test
    void theElementsForgeDrewArePosted() {
        assertEquals(EnumSet.of(ElementType.HEALTH, ElementType.ARMOR, ElementType.FOOD, ElementType.AIR, ElementType.EXPERIENCE, ElementType.HOTBAR),
                drawn(true, false, false), "on foot in survival");
        assertEquals(EnumSet.of(ElementType.HEALTH, ElementType.ARMOR, ElementType.HEALTHMOUNT, ElementType.AIR, ElementType.JUMPBAR, ElementType.HOTBAR),
                drawn(true, true, true), "on a horse in survival");
        assertEquals(EnumSet.of(ElementType.EXPERIENCE, ElementType.HOTBAR), drawn(false, false, false), "creative");
        assertEquals(EnumSet.of(ElementType.JUMPBAR, ElementType.HOTBAR), drawn(false, true, true), "on a horse in creative");
    }
}
