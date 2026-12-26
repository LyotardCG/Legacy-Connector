package org.kylebeep.legacyconnector.core.client;

import net.minecraft.client.Minecraft;

/** The F3 screen's switch. Forge 1.20.1 port: still an option there, as in every old version; the options are not made yet while the first mods load. */
public final class DebugScreen {
    private DebugScreen() {}

    public static boolean shown() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.options != null && mc.options.renderDebug;
    }

    public static void show(boolean show) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) mc.options.renderDebug = show;
    }
}
