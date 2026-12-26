package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The player's part of {@link LivingAttackEvent1201Mixin}: Forge up to 1.20.1 asked {@code LivingAttackEvent} first in {@code Player.hurt}, so a creative
 * player's hits reach it too, with the amount before the difficulty changes it.
 */
@Mixin(Player.class)
public abstract class PlayerAttackEvent1201Mixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$attackEvent(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!DamageHooks1201.attackGoesOn((Player) (Object) this, source, amount)) cir.setReturnValue(false);
    }
}
