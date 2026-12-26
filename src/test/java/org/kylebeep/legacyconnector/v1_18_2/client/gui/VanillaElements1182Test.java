package org.kylebeep.legacyconnector.v1_18_2.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.junit.jupiter.api.Test;

/** The vanilla HUD elements are told apart: a mod asks the layer events for one of them and registers its overlays beside one. */
class VanillaElements1182Test {
    @Test
    void everyElementIsItsOwn() {
        assertNotEquals(ForgeIngameGui1182.POTION_ICONS_ELEMENT, ForgeIngameGui1182.HOTBAR_ELEMENT);
        assertEquals(VanillaGuiLayers.HOTBAR, ForgeIngameGui1182.layerOf(ForgeIngameGui1182.HOTBAR_ELEMENT));
        assertEquals(VanillaGuiLayers.EFFECTS, ForgeIngameGui1182.layerOf(ForgeIngameGui1182.POTION_ICONS_ELEMENT));
        assertEquals(ForgeIngameGui1182.HOTBAR_ELEMENT, ForgeIngameGui1182.elementOf(VanillaGuiLayers.HOTBAR));
    }
}
