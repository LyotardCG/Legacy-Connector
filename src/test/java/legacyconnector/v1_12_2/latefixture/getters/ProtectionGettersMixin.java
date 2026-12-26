package legacyconnector.v1_12_2.latefixture.getters;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentProtection;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Names the method without a descriptor, as mods do: 1.12.2 has one of the name. */
@Mixin(EnchantmentProtection.class)
public abstract class ProtectionGettersMixin {
    @ModifyExpressionValue(method = "getBlastDamageReduction", at = @At(value = "INVOKE",
            target = "Llegacyconnector/v1_12_2/net/minecraft/enchantment/EnchantmentHelper;getMaxEnchantmentLevel(Llegacyconnector/v1_12_2/net/minecraft/enchantment/Enchantment;Llegacyconnector/v1_12_2/net/minecraft/entity/EntityLivingBase;)I"))
    private static int getters$blast(int level, EntityLivingBase entity) {
        return level + 2;
    }
}
