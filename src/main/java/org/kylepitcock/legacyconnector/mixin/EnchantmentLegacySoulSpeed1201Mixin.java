package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacySoulSpeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The soul speed enchantment's effects on an entity whose class overrides 1.20.1's soul speed methods ({@link LegacySoulSpeed}): its location effects are
 * the class's {@code tryAddSoulSpeed()}/{@code removeSoulSpeed()}, its tick effects run while {@code canSpawnSoulSpeedParticle()} answers true.
 */
@Mixin(Enchantment.class)
public abstract class EnchantmentLegacySoulSpeed1201Mixin {
    @Inject(method = "runLocationChangedEffects", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacySoulSpeedLocation(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, LivingEntity entity, CallbackInfo ci) {
        if (LegacySoulSpeed.skipLocationEffects((Enchantment) (Object) this, level, entity)) ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacySoulSpeedTick(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, CallbackInfo ci) {
        if (LegacySoulSpeed.skipTickEffects((Enchantment) (Object) this, level, entity)) ci.cancel();
    }
}
