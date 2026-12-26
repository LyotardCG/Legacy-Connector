package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.LivingSteps1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What 1.12.2 mods' hooks on the armour step leave of a hit ({@link LivingSteps1122#armour}); Forge 1.20.1 has no event with the armour's reduction. */
@Mixin(LivingEntity.class)
public abstract class LivingArmourStep1122Mixin {
    @ModifyReturnValue(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"))
    private float legacyconnector$armourStep(float after, DamageSource source, float before) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!LegacyMods.hasFamily("1.12.2") || !LivingSteps1122.armourHooked(self)
                || !(EntityBridge1122.wrap(self) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase view)) return after;
        return before - LivingSteps1122.armour(view, legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(source), before, before - after);
    }
}
