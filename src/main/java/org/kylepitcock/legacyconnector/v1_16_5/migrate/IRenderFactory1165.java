package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

/** Forge 36's {@code net.minecraftforge.fml.client.registry.IRenderFactory}: makes an entity renderer from the dispatcher ({@link RenderingRegistry1165}). */
@FunctionalInterface
public interface IRenderFactory1165<T extends Entity> {
    EntityRenderer<? super T> createRenderFor(EntityRenderDispatcher manager);
}
