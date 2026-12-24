package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.core.client.TranslatedRenderGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A render layer a translated mod added to a (vanilla or modern) living entity renderer that throws (also a {@link LinkageError} of a missing optional
 * library) is left out from then on instead of ending the game ({@link TranslatedRenderGuard}); other layers draw as before.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingRenderLayerGuardMixin {
    @WrapOperation(method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"),
            require = 0)
    private void legacyconnector$guardTranslatedLayer(RenderLayer<?, ?> layer, PoseStack pose, MultiBufferSource buffers, int light, Entity entity, float a,
            float b, float c, float d, float e, float f, Operation<Void> original) {
        TranslatedRenderGuard.render(layer, pose, () -> original.call(layer, pose, buffers, light, entity, a, b, c, d, e, f));
    }
}
