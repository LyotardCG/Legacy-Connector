package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The levels 1.12.2 mods' hooks on the old enchantment getters give ({@link EnchantmentGetters1122}); nothing without such a hook. */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentGetters1122Mixin {
    @ModifyReturnValue(method = "getMobLooting", at = @At("RETURN"))
    private static int legacyconnector$looting(int level, LivingEntity entity) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.looting(entity, level) : level;
    }

    @ModifyReturnValue(method = "getKnockbackBonus", at = @At("RETURN"))
    private static int legacyconnector$knockback(int level, LivingEntity entity) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.knockback(entity, level) : level;
    }

    @ModifyReturnValue(method = "getFireAspect", at = @At("RETURN"))
    private static int legacyconnector$fireAspect(int level, LivingEntity entity) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.fireAspect(entity, level) : level;
    }

    @ModifyReturnValue(method = "getBlockEfficiency", at = @At("RETURN"))
    private static int legacyconnector$efficiency(int level, LivingEntity entity) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.efficiency(entity, level) : level;
    }

    @ModifyReturnValue(method = "getFishingSpeedBonus", at = @At("RETURN"))
    private static int legacyconnector$lure(int level, ItemStack rod) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.lure(rod, level) : level;
    }

    @ModifyReturnValue(method = "getFishingLuckBonus", at = @At("RETURN"))
    private static int legacyconnector$fishingLuck(int level, ItemStack rod) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.fishingLuck(rod, level) : level;
    }
}
