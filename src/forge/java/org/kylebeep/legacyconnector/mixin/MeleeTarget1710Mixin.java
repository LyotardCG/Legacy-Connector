package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_7_10.bridge.Enchantments1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A melee hit tells the legacy enchantments whom it hits: 1.6.4's {@code calcModifierLiving(level, target)}. */
@Mixin(Player.class)
public abstract class MeleeTarget1710Mixin {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageBonus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/MobType;)F"))
    private float legacyconnector$target(ItemStack weapon, MobType type, Operation<Float> original, @Local(argsOnly = true) Entity target) {
        if (!(target instanceof LivingEntity living)) return original.call(weapon, type);
        Enchantments1710.TARGET.set(living);
        try {
            return original.call(weapon, type);
        } finally {
            Enchantments1710.TARGET.remove();
        }
    }
}
