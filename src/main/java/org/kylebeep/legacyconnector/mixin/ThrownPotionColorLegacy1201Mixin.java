package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPotionUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The splash's colour, as {@link ItemColorsPotionLegacy1201Mixin}. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionColorLegacy1201Mixin {
    @ModifyExpressionValue(method = "onHit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/alchemy/PotionContents;getColor()I"), require = 0)
    private int legacyconnector$splashColor(int color) {
        return LegacyPotionUtils.legacyColor(((ThrownPotion) (Object) this).getItem(), color);
    }
}
