package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_20_1.Caps1201;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code ItemStack.OPTIONAL_STREAM_CODEC} (the non-empty codec writes through it): a stack's legacy capability data goes into its component before
 * the stack is sent ({@link Caps1201#writeBack}).
 */
@Mixin(targets = "net.minecraft.world.item.ItemStack$1")
public abstract class ItemStackStreamCodecCapsMixin {
    @Inject(method = "encode(Lnet/minecraft/network/RegistryFriendlyByteBuf;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void legacyconnector$writeBackCaps(RegistryFriendlyByteBuf buf, ItemStack stack, CallbackInfo ci) {
        Caps1201.writeBack(stack);
    }
}
