package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** Forge 28-31's {@code IRenderHandler}: draws a dimension's sky or clouds instead of the game ({@link RenderHandlers1152}). */
@FunctionalInterface
public interface LegacyRenderHandler1152 {
    void render(int ticks, float partialTicks, ClientLevel level, Minecraft minecraft);
}
