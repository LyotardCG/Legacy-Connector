package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.core.StackHolders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The network side of {@link ItemStackSaveHolderMixin}: a stack whose enchantment holders belong to another registry set (an item a legacy
 * mod enchanted on the client with the integrated server's registries, then picked from the creative inventory) could not be encoded:
 * "Can't find id for ... minecraft:sharpness" disconnected the player. {@code ItemStack.OPTIONAL_STREAM_CODEC} (every stack in a packet,
 * nested ones included) encodes a copy whose holders were looked up again by key in the connection's registries; a stack without
 * foreign holders is encoded as it is.
 */
@Mixin(targets = "net.minecraft.world.item.ItemStack$1")
public abstract class ItemStackStreamHolderMixin {
    @ModifyVariable(method = "encode(Lnet/minecraft/network/RegistryFriendlyByteBuf;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), argsOnly = true,
            require = 0)
    private ItemStack legacyconnector$repairForeignHolders(ItemStack stack, RegistryFriendlyByteBuf buf) {
        return StackHolders.forEncoding(stack, buf.registryAccess());
    }
}
