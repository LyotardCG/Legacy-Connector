package org.kylebeep.legacyconnector.core.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;

/**
 * The F3 screen's switches, options in every old version. 1.21.1 keeps them in the HUD, which the game makes after the mods are loaded: until then
 * {@code Minecraft.getDebugOverlay()} throws, and the options read false.
 */
public final class DebugScreen {
    private DebugScreen() {}

    /** The overlay, or null while there is no HUD yet. */
    public static DebugScreenOverlay overlay() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null || mc.gui == null ? null : mc.getDebugOverlay();
    }

    public static boolean shown() {
        var overlay = overlay();
        return overlay != null && overlay.showDebugScreen();
    }

    public static void show(boolean show) {
        var overlay = overlay();
        if (overlay != null && overlay.showDebugScreen() != show) overlay.toggleOverlay();
    }
}
