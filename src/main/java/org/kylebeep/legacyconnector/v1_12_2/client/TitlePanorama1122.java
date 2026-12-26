package org.kylebeep.legacyconnector.v1_12_2.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.PanoramaRenderer;

/** The turning panorama behind the title screen, counted in ticks as the old title screen did (0.1 degrees each). */
public final class TitlePanorama1122 {
    private static final float DEGREES_PER_TICK = 0.1F;

    private TitlePanorama1122() {}

    private static Object panorama() {
        return Fields1122.get(Screen.class, null, "PANORAMA");
    }

    public static float ticks() {
        return Fields1122.get(PanoramaRenderer.class, panorama(), "spin") instanceof Float spin ? spin / DEGREES_PER_TICK : 0.0F;
    }

    public static void setTicks(int ticks) {
        Object panorama = panorama();
        if (panorama != null) Fields1122.set(PanoramaRenderer.class, panorama, "spin", ticks * DEGREES_PER_TICK % 360.0F);
    }
}
