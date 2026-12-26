package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.14's {@code dispatcher.shouldRenderShadow()}: 1.15 kept the setter only. */
@Mixin(EntityRenderDispatcher.class)
public interface EntityShadowAccess1144 {
    @Accessor("shouldRenderShadow")
    boolean legacyconnector$shouldRenderShadow();
}
