package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge 1.12's share tag on the network form of a stack ({@code ItemStack.OPTIONAL_STREAM_CODEC}, the anonymous {@code ItemStack$1}):
 * a hosted 1.12 item that overrides getNBTShareTag / getShareTag sends that tag, and one that overrides readNBTShareTag keeps what it
 * makes of a received one ({@link org.kylebeep.legacyconnector.v1_12_2.bridge.ShareTags1122}). Forge 1.7.10's share tag (a hosted 1.7.10
 * or older item whose getShareTag answers false sends no tag) is applied on the same call
 * ({@link org.kylebeep.legacyconnector.v1_7_10.bridge.ShareTags1710}). Every other stack is untouched.
 */
@Mixin(targets = "net.minecraft.world.item.ItemStack$1")
public abstract class ItemStackShareTag1122Mixin {
    @WrapOperation(method = "encode(Lnet/minecraft/network/RegistryFriendlyByteBuf;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/component/PatchedDataComponentMap;asPatch()Lnet/minecraft/core/component/DataComponentPatch;"))
    private DataComponentPatch legacyconnector$shareTag(PatchedDataComponentMap components, Operation<DataComponentPatch> original,
            RegistryFriendlyByteBuf buffer, ItemStack stack) {
        DataComponentPatch sent = org.kylebeep.legacyconnector.v1_12_2.bridge.ShareTags1122.outgoing(stack, original.call(components));
        sent = org.kylebeep.legacyconnector.v1_7_10.bridge.ShareTags1710.outgoing(stack, sent);
        return org.kylebeep.legacyconnector.core.LegacyStackData.withoutCaps(sent); // PacketBuffer.writeItemStack sent the item, count, damage and share tag
    }

    @ModifyReturnValue(method = "decode(Lnet/minecraft/network/RegistryFriendlyByteBuf;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private ItemStack legacyconnector$readShareTag(ItemStack stack) {
        return org.kylebeep.legacyconnector.v1_12_2.bridge.ShareTags1122.incoming(stack);
    }
}
