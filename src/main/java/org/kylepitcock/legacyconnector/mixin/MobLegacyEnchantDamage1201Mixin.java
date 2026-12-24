package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantDamageEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The post-attack effects of a mob's melee hit ({@code Mob.doHurtTarget}): a translated 1.20.1 entity's own {@code doEnchantDamageEffects} ({@link LegacyEnchantDamageEffects}). */
@Mixin(Mob.class)
public abstract class MobLegacyEnchantDamage1201Mixin {
    @Redirect(method = "doHurtTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffects("
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void legacyconnector$legacyEnchantDamage(ServerLevel level, Entity target, DamageSource source) {
        LegacyEnchantDamageEffects.postAttack(this, level, target, source);
    }
}
