package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.enchantment.Enchantment;
import org.kylebeep.legacyconnector.core.data.CompatEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The lowest level a legacy enchantment gives itself ({@link CompatEnchantments#MIN_LEVEL}); 1.21.1 answers 1 for every enchantment (#717). */
@Mixin(Enchantment.class)
public abstract class EnchantmentLegacyMinLevelMixin {
    @ModifyReturnValue(method = "getMinLevel", at = @At("RETURN"), require = 0)
    private int legacyconnector$minLevel(int original) {
        return CompatEnchantments.minLevel((Enchantment) (Object) this, original);
    }
}
