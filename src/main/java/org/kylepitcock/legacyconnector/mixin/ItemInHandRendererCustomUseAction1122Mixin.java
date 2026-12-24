package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.CustomUseAction1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.12.2 placed a held item in use with NO transform when its use action was an unknown (mod added) {@code EnumAction}; a mod then moved it
 * itself in its RenderSpecificHandEvent handler (Electroblob's Wizardry re-applies the arm translation). 1.21.1 always applies the arm
 * transform for a use animation, so the item was moved twice (the wand shrank and sank while casting). The arm transform is skipped for such an item.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererCustomUseAction1122Mixin {
    @WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"), require = 0)
    private void legacyconnector$skipArmTransformForCustomAction(ItemInHandRenderer self, PoseStack pose, HumanoidArm arm, float equip,
            Operation<Void> original, @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) ItemStack stack) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null && player.isUsingItem() && player.getUsedItemHand() == hand && stack.getItem() instanceof CustomUseAction1122 c
                && c.legacyconnector$customUseAction(stack)) return;
        original.call(self, pose, arm, equip);
    }
}
