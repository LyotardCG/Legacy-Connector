package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.kylepitcock.legacyconnector.v1_7_10.client.CoremodClientSites;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook sites of 1.7.10 on the client (generic, {@code CoremodSites.Client}): the first-person item drawing end ({@code HAND_ITEMS_END}), the
 * main hand stack drawn ({@code HAND_ITEM}) and the swing the hands are drawn with ({@code HAND_SWING}). A no-op
 * without such a hook. The other client places of this round are in {@code ClientPickBlockHookMixin}, {@code MouseTurnHookMixin} and
 * {@code PlayerBlockReachHookMixin}.
 */
@CoremodHook
@Mixin(ItemInHandRenderer.class)
public abstract class ClientHandCoremodHookMixin {
    @ModifyExpressionValue(method = "renderHandsWithItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getAttackAnim(F)F"), require = 0)
    private float legacyconnector$coremodHandSwing(float swing, float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers, LocalPlayer player,
            int light) {
        return CoremodSites.Client.HAND_SWING.listed() ? CoremodSites.Client.handSwing(swing, player, partialTick) : swing;
    }

    @ModifyExpressionValue(method = "renderHandsWithItems", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;mainHandItem:Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack legacyconnector$coremodHandItem(ItemStack stack, float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers,
            LocalPlayer player, int light) {
        return CoremodSites.Client.HAND_ITEM.listed() ? CoremodSites.Client.handItem(stack, player) : stack;
    }

    @Inject(method = "renderHandsWithItems", at = @At("TAIL"), require = 0)
    private void legacyconnector$coremodHandItemsEnd(float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers, LocalPlayer player, int light, CallbackInfo ci) {
        if (CoremodSites.Client.HAND_ITEMS_END.listed() || CoremodSites.Client.HAND_RENDERED.listed()) CoremodClientSites.handItemsEnd(partialTick, pose, buffers, light);
    }
}
