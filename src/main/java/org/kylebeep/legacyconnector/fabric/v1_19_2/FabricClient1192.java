package org.kylebeep.legacyconnector.fabric.v1_19_2;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.ItemRenderer;

/** Client calls of Fabric API 1.19.2 that were gone by 1.20.1. */
public final class FabricClient1192 {
    private FabricClient1192() {}

    /** {@code Screens.getItemRenderer(screen)}: a screen has no item renderer of its own any more. */
    public static ItemRenderer getItemRenderer(Screen screen) {
        return Minecraft.getInstance().getItemRenderer();
    }
}
