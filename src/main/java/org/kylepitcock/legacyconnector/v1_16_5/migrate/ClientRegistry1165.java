package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Forge 36's {@code net.minecraftforge.fml.client.registry.ClientRegistry} (the loader renames it to this class, {@code forward/1.16.5/forge-classes.tsv}).
 * Key bindings and entity shaders go to the later Forge's {@code ClientRegistry} of the layer; a block entity renderer bound with its dispatcher factory
 * becomes a 1.17+ provider in vanilla's {@code BlockEntityRenderers}, the dispatcher taken from the provider context.
 */
public final class ClientRegistry1165 {
    private ClientRegistry1165() {}

    public static void registerKeyBinding(KeyMapping key) {
        legacyconnector.v1_20_1.net.minecraftforge.client.ClientRegistry.registerKeyBinding(key);
    }

    public static void registerEntityShader(Class<?> entityClass, ResourceLocation shader) {
        legacyconnector.v1_20_1.net.minecraftforge.client.ClientRegistry.registerEntityShader(entityClass, shader);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends BlockEntity> void bindTileEntityRenderer(BlockEntityType<T> type,
            Function<? super BlockEntityRenderDispatcher, ? extends BlockEntityRenderer<? super T>> factory) {
        BlockEntityRenderers.register(type, context -> (BlockEntityRenderer) factory.apply(context.getBlockEntityRenderDispatcher()));
    }
}
