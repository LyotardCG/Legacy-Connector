package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.core.EnchantmentLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Enchantments a mod of 1.12.2 or older gave a recipe result while it loaded become real on the stack that is crafted ({@link EnchantmentLists#copied}). */
@Mixin(ItemStack.class)
public abstract class ItemStackWaitingEnchantmentsMixin {
    @Inject(method = "copy", at = @At("RETURN"))
    private void mcc$waitingEnchantments(CallbackInfoReturnable<ItemStack> cir) {
        EnchantmentLists.copied(cir.getReturnValue());
    }
}
