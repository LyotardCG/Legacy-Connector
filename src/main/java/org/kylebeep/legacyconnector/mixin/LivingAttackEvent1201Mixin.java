package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge up to 1.20.1 asked {@code LivingAttackEvent} as the first thing in {@code hurt}, on both sides and before any other question (invulnerable, dead,
 * creative, difficulty); a cancelled event answered false. NeoForge's {@code LivingIncomingDamageEvent} comes after all of them, on the server only. Players
 * are asked from their own {@code hurt} ({@link PlayerAttackEvent1201Mixin}, {@link ClientPlayerAttackEvent1201Mixin}), so not a second time here.
 */
@Mixin(LivingEntity.class)
public abstract class LivingAttackEvent1201Mixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$attackEvent(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof Player) && !DamageHooks1201.attackGoesOn(self, source, amount)) cir.setReturnValue(false);
    }
}
