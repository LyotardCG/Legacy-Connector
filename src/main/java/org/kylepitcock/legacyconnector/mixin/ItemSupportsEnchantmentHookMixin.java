package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook sites (generic, {@code CoremodSites1122.ENCHANT_FITS} and {@code DAMAGE_ENCHANT_FITS}): 1.12.2 coremods put a hook last in
 * {@code Enchantment.canApply} (and the damage enchantments' own) that lets an enchantment fit an item the game says it does not. 1.20.1 still
 * has that method ({@code Enchantment.canEnchant}; the overrides of the damage, digging and thorns enchantments call it). A no-op without such hooks.
 */
@CoremodHook
@Mixin(Enchantment.class)
public abstract class ItemSupportsEnchantmentHookMixin {
    @Inject(method = "canEnchant", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$coremodEnchantmentFits(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !(CoremodSites1122.ENCHANT_FITS.listed() || CoremodSites1122.DAMAGE_ENCHANT_FITS.listed())) return;
        if (CoremodSites1122.enchantmentFits(net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.wrapAsHolder((Enchantment) (Object) this), stack)) cir.setReturnValue(true);
    }
}
