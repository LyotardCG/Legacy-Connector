package org.kylebeep.legacyconnector.v1_15_2.world;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** Forge 31's {@code SkyRenderHandler}: an {@code IRenderHandler} that gets the matrices. */
@FunctionalInterface
public interface LegacySkyHandler1152 extends LegacyRenderHandler1152 {
    @Override
    default void render(int ticks, float partialTicks, ClientLevel level, Minecraft minecraft) {
        render(ticks, partialTicks, new PoseStack(), level, minecraft);
    }

    void render(int ticks, float partialTicks, PoseStack pose, ClientLevel level, Minecraft minecraft);
}
