package legacyconnector.v1_12_2.latefixture.getters;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A mod's own looting enchantment, as the loader hands its hook over (#717); the other getters stay as they are. */
@Mixin(EnchantmentHelper.class)
public abstract class HelperGettersMixin {
    @ModifyReturnValue(method = "getLootingModifier", at = @At("RETURN"))
    private static int getters$looting(int level, EntityLivingBase entity) {
        return level + 2;
    }
}
