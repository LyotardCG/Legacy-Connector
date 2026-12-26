package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 1.20.1 ran frost walker and soul speed with the entity's level, which mods hook, not with the boots' own. */
@Mixin(Enchantment.class)
public abstract class EnchantmentLocationLevelLegacy1201Mixin {
    @ModifyVariable(method = "runLocationChangedEffects", at = @At("HEAD"), argsOnly = true, require = 0)
    private int legacyconnector$entityLevel(int level, @Local(argsOnly = true) LivingEntity entity) {
        return EnchantmentQueries1201.locationLevel((Enchantment) (Object) this, entity, level);
    }
}
