package org.kylepitcock.legacyconnector.v1_18_2.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;

/** Forge 1.18.2's {@code IIngameOverlay} (Forge 43: {@code IGuiOverlay}): a HUD layer of a mod, registered with {@link OverlayRegistry1182}. */
@FunctionalInterface
public interface IIngameOverlay1182 {
    void render(ForgeIngameGui1182 gui, PoseStack poseStack, float partialTicks, int width, int height);
}
