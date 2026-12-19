package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.EventBridge1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** 1.7.10 armour pieces already absorbed their share by 1.7.10's rules ({@code EventBridge1710.specialArmor}); the modern maths counts only the rest. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLegacyArmorMixin {
    @ModifyArg(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"), index = 1)
    private float legacyconnector$withoutLegacyArmor(float armor) {
        // only when this hit's legacy armour went through the legacy formula (EventBridge1710.specialArmor), as upstream 0.6.0
        if (!EventBridge1710.takePlainHit((LivingEntity) (Object) this)) return armor;
        float legacy = EventBridge1710.legacyArmorPoints((LivingEntity) (Object) this);
        return legacy <= 0 ? armor : Math.max(0, armor - legacy);
    }
}
