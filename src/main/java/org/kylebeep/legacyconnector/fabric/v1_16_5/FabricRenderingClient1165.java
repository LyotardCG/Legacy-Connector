package org.kylebeep.legacyconnector.fabric.v1_16_5;

import java.util.function.Function;
import net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ClientRegistry1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.RenderingRegistry1165;

/** Renderers registered with a factory over the dispatcher, as until 1.16.5: the same way as a Forge 1.16.5 mod's. */
public final class FabricRenderingClient1165 {
    private FabricRenderingClient1165() {}

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void register(EntityRendererRegistry registry, EntityType type, ClientEntityRendererFactory factory) {
        RenderingRegistry1165.registerEntityRenderingHandler(type,
                manager -> (net.minecraft.client.renderer.entity.EntityRenderer) factory.create(manager,
                        new ClientEntityRendererFactory.Context(Minecraft.getInstance().getItemRenderer())));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void register(BlockEntityRendererRegistry registry, BlockEntityType type, Function factory) {
        ClientRegistry1165.bindTileEntityRenderer((BlockEntityType<BlockEntity>) type,
                (Function<BlockEntityRenderDispatcher, BlockEntityRenderer<BlockEntity>>) factory);
    }
}
