package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.ClientHooks;
import org.kylepitcock.legacyconnector.v1_16_5.client.model.PerspectiveStack1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A legacy model's perspective transform runs on a fresh pose stack folded into the item renderer's, as Forge 36-40 ran it ({@link PerspectiveStack1165}). */
@Mixin(value = ClientHooks.class, remap = false)
public abstract class PerspectiveStackMixin {
    @WrapOperation(method = "handleCameraTransforms", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/BakedModel;applyTransform(Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Z)Lnet/minecraft/client/resources/model/BakedModel;"))
    private static BakedModel legacyconnector$legacyPerspective(BakedModel model, ItemDisplayContext context, PoseStack pose, boolean leftHand,
            Operation<BakedModel> original) {
        return PerspectiveStack1165.apply(model, pose, stack -> original.call(model, context, stack, leftHand));
    }
}
