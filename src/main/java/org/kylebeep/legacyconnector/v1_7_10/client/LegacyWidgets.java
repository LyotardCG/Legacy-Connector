package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

/**
 * 1.7.10's {@code textures/gui/widgets.png} (hotbar, hotbar selection, the three button states). Vanilla split the sheet into GUI
 * sprites in 1.20.2, but legacy buttons, sliders and check boxes ({@code GuiUtils.drawContinuousTexturedBox}) still blit from it,
 * so it is composed once from the modern sprites at the old positions and registered under the old name.
 */
public final class LegacyWidgets {
    public static final ResourceLocation LOCATION = new ResourceLocation("textures/gui/widgets.png");
    private static boolean done;

    private LegacyWidgets() {}

    /** Registers the sheet the first time anything binds it (render thread). */
    public static void ensure() {
        if (done || !RenderSystem.isOnRenderThread()) return;
        done = true;
        // the host still ships the sheet (Minecraft before 1.20.2): composing it would replace the real one with an empty one
        if (net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(LOCATION).isPresent()) return;
        try {
            NativeImage sheet = new NativeImage(NativeImage.Format.RGBA, 256, 256, true);
            LegacyToastSheet.put(sheet, "hud/hotbar", 0, 0);
            LegacyToastSheet.put(sheet, "hud/hotbar_selection", 0, 22);
            LegacyToastSheet.put(sheet, "widget/button_disabled", 0, 46);
            LegacyToastSheet.put(sheet, "widget/button", 0, 66);
            LegacyToastSheet.put(sheet, "widget/button_highlighted", 0, 86);
            // the off hand slots (1.9) and the lock buttons (1.8)
            LegacyToastSheet.put(sheet, "hud/hotbar_offhand_left", 24, 22);
            LegacyToastSheet.put(sheet, "hud/hotbar_offhand_right", 53, 22);
            String[] states = {"", "_highlighted", "_disabled"};
            for (int i = 0; i < states.length; i++) {
                LegacyToastSheet.put(sheet, "widget/locked_button" + states[i], 0, 146 + i * 20);
                LegacyToastSheet.put(sheet, "widget/unlocked_button" + states[i], 20, 146 + i * 20);
            }
            Minecraft.getInstance().getTextureManager().register(LOCATION, new DynamicTexture(sheet));
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/Gui").warn("Could not compose the legacy widgets sheet: {}", e.toString());
        }
    }
}
