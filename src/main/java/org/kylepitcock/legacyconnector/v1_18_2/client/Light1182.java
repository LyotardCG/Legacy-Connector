package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.Level;

/** 1.18.2's {@code LightTexture.getBrightness(level, light)}: 1.19 takes the level's dimension type. Client only (LightTexture). */
public final class Light1182 {
    private Light1182() {}

    public static float getBrightness(Level level, int light) {
        return LightTexture.getBrightness(level.dimensionType(), light);
    }
}
