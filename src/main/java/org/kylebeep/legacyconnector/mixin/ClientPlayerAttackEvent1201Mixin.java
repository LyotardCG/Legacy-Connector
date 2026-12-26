package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The client's players answer {@code hurt} without asking anything; Forge up to 1.20.1 posted {@code LivingAttackEvent} there and ignored its answer. */
@Mixin({LocalPlayer.class, RemotePlayer.class})
public abstract class ClientPlayerAttackEvent1201Mixin {
    @Inject(method = "hurt", at = @At("HEAD"))
    private void legacyconnector$attackEvent(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        DamageHooks1201.attackGoesOn((Player) (Object) this, source, amount);
    }
}
