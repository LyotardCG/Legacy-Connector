package org.kylebeep.legacyconnector.v1_11_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiMainMenu;

/** Members of client classes whose 1.11.2 shape 1.12 changed (kept apart from {@link Redirects1112}, which servers load). */
public final class Redirects1112Client {
    private Redirects1112Client() {}

    public static int panoramaTimer(GuiMainMenu menu) {
        return GuiMainMenu.mcc$panoramaTicks(menu);
    }

    public static void setPanoramaTimer(GuiMainMenu menu, int ticks) {
        GuiMainMenu.mcc$setPanoramaTicks(menu, ticks);
    }
}
