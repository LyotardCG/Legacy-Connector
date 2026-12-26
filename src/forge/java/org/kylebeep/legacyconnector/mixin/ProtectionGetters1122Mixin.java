package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The levels 1.12.2 mods' hooks on the old enchantment getters give ({@link EnchantmentGetters1122}); nothing without such a hook. */
@Mixin(ProtectionEnchantment.class)
public abstract class ProtectionGetters1122Mixin {
    @ModifyReturnValue(method = "getFireAfterDampener", at = @At("RETURN"))
    private static int legacyconnector$burning(int modern, LivingEntity entity, int ticks) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.burning(entity, ticks, modern) : modern;
    }

    @ModifyReturnValue(method = "getExplosionKnockbackAfterDampener", at = @At("RETURN"))
    private static double legacyconnector$blast(double modern, LivingEntity entity, double factor) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.blast(entity, factor, modern) : modern;
    }
}
