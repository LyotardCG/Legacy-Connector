package org.kylebeep.legacyconnector.v1_7_10.client;

import net.minecraft.client.Minecraft;
import org.kylebeep.legacyconnector.core.client.ContainerBackgrounds;

/** A 1.7.10 or 1.12.2 screen has drawn its default background: background listeners of the mods of 1.13.2 to 1.20.1 hear about it as for any screen. */
public final class LegacyBackgrounds {
    private LegacyBackgrounds() {}

    /** {@code legacy}: the screen that drew. One that another screen draws inside itself has no modern screen and is passed over. */
    public static void drawn(Object legacy) {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof ScreenGuard.Host host && host.mcc$hosted() == legacy) ContainerBackgrounds.drawn(screen, RenderContext.gui());
    }
}
