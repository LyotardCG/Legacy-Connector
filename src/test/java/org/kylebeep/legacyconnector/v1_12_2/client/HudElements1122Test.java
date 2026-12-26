package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraftforge.client.GuiIngameForge;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.client.HudElements1122.Element;

/** Which elements of the HUD a mod's own HUD class draws. */
class HudElements1122Test {
    static class Hearts extends GuiIngameForge {
        Hearts() {
            super(null);
        }

        @Override
        public void renderHealth(int width, int height) {
        }
    }

    static class HeartsAndName extends Hearts {
        @Override
        public void renderToolHightlight(legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution res) {
        }

        /** Not the element: other parameters. */
        void renderFood(int width) {
        }
    }

    @Test
    void onlyWhatAClassOverrides() {
        assertEquals(Set.of(), HudElements1122.own(GuiIngameForge.class));
        assertEquals(EnumSet.of(Element.HEALTH), HudElements1122.own(Hearts.class));
        assertEquals(EnumSet.of(Element.HEALTH, Element.TOOL_HIGHLIGHT), HudElements1122.own(HeartsAndName.class));
    }
}
