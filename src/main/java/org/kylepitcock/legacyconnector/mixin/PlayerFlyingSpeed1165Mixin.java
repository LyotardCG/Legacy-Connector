package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Entities1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A player's legacy {@code flyingSpeed} (up to 1.19.2 a field; see {@link LivingEntityFlyingSpeed1165Mixin}). 1.19.2's Player.aiStep let the inventory
 * tick (an item may set the field) before the movement that reads it, then reset it to 0.02 (0.026 sprinting), and its travel used the abilities'
 * speed while the player flew. 1.21.1's Player overrides getFlyingSpeed with those same answers, so the LivingEntity hook never reached a player: a
 * value an item wrote now answers for the movement of that tick unless the player flies by abilities, and is cleared when aiStep ends.
 */
@Mixin(Player.class)
public abstract class PlayerFlyingSpeed1165Mixin {
    @Shadow @Final private Abilities abilities;

    @Inject(method = "getFlyingSpeed", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyFlyingSpeed(CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        if (this.abilities.flying && !self.isPassenger()) return;
        float written = ((Entities1165.FlyingSpeed) self).legacyconnector$writtenFlyingSpeed();
        if (!Float.isNaN(written)) cir.setReturnValue(written);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void legacyconnector$resetFlyingSpeed(CallbackInfo ci) {
        ((Entities1165.FlyingSpeed) (Object) this).legacyconnector$setFlyingSpeed(Float.NaN);
    }
}
