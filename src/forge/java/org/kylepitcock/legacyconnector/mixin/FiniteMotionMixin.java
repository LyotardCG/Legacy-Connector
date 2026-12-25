package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A velocity that is not a number is not taken; the entity keeps the one it had. Legacy mobs push others by {@code dx / (dx * dx + dz * dz)}
 * (Twilight Forest's hydra), which is 0/0 for an entity exactly at their centre: its position became NaN, then its rotation and whatever it hit.
 */
@Mixin(Entity.class)
public abstract class FiniteMotionMixin {
    @Inject(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$onlyFinite(Vec3 motion, CallbackInfo ci) {
        // one sum tells for the three: any NaN or infinite part makes it NaN or infinite
        if (!Double.isFinite(motion.x + motion.y + motion.z)) ci.cancel();
    }
}
