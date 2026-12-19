package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.forge.AttackEnchantHooks;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The legacy melee bonus sites where net.minecraft.world.entity.player.Player's attack asks for the enchantment bonuses ({@link AttackEnchantHooks}). */
@CoremodHook
@Mixin(net.minecraft.world.entity.player.Player.class)
public abstract class AttackEnchantHookMixin {
    @WrapOperation(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageBonus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/MobType;)F"),
            require = 0)
    private float legacyconnector$coremodMeleeDamage(ItemStack tool, MobType type, Operation<Float> original, @Local(argsOnly = true) Entity target) {
        return AttackEnchantHooks.damageBonus((LivingEntity) (Object) this, tool, target, original.call(tool, type));
    }

    @WrapOperation(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getKnockbackBonus(Lnet/minecraft/world/entity/LivingEntity;)I"), require = 0)
    private int legacyconnector$coremodKnockback(LivingEntity attacker, Operation<Integer> original, @Local(argsOnly = true) Entity target) {
        return AttackEnchantHooks.knockback(attacker, target, original.call(attacker));
    }
}
