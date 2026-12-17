package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * Forge 36's {@code net.minecraftforge.fml.client.registry.RenderingRegistry} (removed in Forge 37; the loader renames it to this class): an entity renderer
 * factory taking the dispatcher becomes a 1.17+ provider in vanilla's {@code EntityRenderers}, the dispatcher taken from the provider context.
 */
public final class RenderingRegistry1165 {
    private RenderingRegistry1165() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends Entity> void registerEntityRenderingHandler(EntityType<T> type, IRenderFactory1165<? super T> factory) {
        EntityRenderers.register(type, context -> (EntityRenderer) factory.createRenderFor(context.getEntityRenderDispatcher()));
    }
}
