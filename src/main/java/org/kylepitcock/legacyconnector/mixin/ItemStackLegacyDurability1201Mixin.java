package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyDurability1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge 1.20.1's {@code isDamageableItem}: asks a translated 1.20.1 item that declares {@code isDamageable(ItemStack)} ({@link LegacyDurability1201}). */
@Mixin(ItemStack.class)
public abstract class ItemStackLegacyDurability1201Mixin {
    @Inject(method = "isDamageableItem", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyDamageable(CallbackInfoReturnable<Boolean> cir) {
        Boolean legacy = LegacyDurability1201.isDamageableItem((ItemStack) (Object) this);
        if (legacy != null) cir.setReturnValue(legacy);
    }
}
