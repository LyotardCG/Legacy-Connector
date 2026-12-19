package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site of living entity rendering (generic, {@link CoremodSitesClient#INVISIBLE_OPACITY}): the opacity 1.7.10 drew an invisible entity
 * with when the player may see it (0.15; modern: the model tint {@code 0x26FFFFFF}). A no-op without such a hook.
 */
@CoremodHook
@Mixin(LivingEntityRenderer.class)
public abstract class ClientLivingRenderHookMixin {
    /** The model tint of a seen invisible entity (1.20.1 passes it as an alpha of {@code 0.15F}; 1.21 packs it as 654311423). */
    private static final int SEEN_INVISIBLE = 0x26FFFFFF;

    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"),
            require = 0)
    private void legacyconnector$coremodInvisibleOpacity(EntityModel<?> model, PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a,
            Operation<Void> original, @Local(argsOnly = true) LivingEntity entity) {
        if (a == 0.15F && CoremodSitesClient.INVISIBLE_OPACITY.listed()) {
            int color = CoremodSitesClient.invisibleColor(entity, SEEN_INVISIBLE);
            r = (color >> 16 & 0xFF) / 255F; g = (color >> 8 & 0xFF) / 255F; b = (color & 0xFF) / 255F; a = (color >>> 24) / 255F;
        }
        original.call(model, pose, buffer, light, overlay, r, g, b, a);
    }
}
