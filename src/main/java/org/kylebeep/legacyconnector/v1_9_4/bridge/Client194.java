package org.kylebeep.legacyconnector.v1_9_4.bridge;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** The client half of {@link Redirects194}: client members of 1.8.9 and 1.9.x whose later form has another shape. */
public final class Client194 {
    private Client194() {}

    /** {@code TileEntityRendererDispatcher.cacheActiveRenderInfo}: since 1.10 the renderers are also told what the player looks at. */
    public static void cacheActiveRenderInfo(TileEntityRendererDispatcher dispatcher, World world, TextureManager textures, FontRenderer font, Entity viewer, float partialTicks) {
        dispatcher.prepare(world, textures, font, viewer, Minecraft.mcc$get$objectMouseOver(Minecraft.getMinecraft()), partialTicks);
    }
}
