package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.forge.AttackEnchantHooks;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The legacy armour protection sites where LivingEntity asks for the enchantments' protection ({@link AttackEnchantHooks}). */
@CoremodHook
@Mixin(LivingEntity.class)
public abstract class ArmorProtectionHookMixin {
    @WrapOperation(method = "getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageProtection(Ljava/lang/Iterable;Lnet/minecraft/world/damagesource/DamageSource;)I"),
            require = 0)
    private int legacyconnector$coremodProtection(Iterable<ItemStack> armour, DamageSource source, Operation<Integer> original) {
        return AttackEnchantHooks.protection((LivingEntity) (Object) this, source, original.call(armour, source));
    }
}
