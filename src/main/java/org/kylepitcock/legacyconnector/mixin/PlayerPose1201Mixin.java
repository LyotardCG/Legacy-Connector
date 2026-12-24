package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PoseCheck1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The player's pose check is 1.20.1's {@code canEnterPose} again ({@code EntityPose1201Mixin}: same body, plus what 1.20.1 mods inject there). */
@Mixin(value = Player.class, priority = 100)
public abstract class PlayerPose1201Mixin {
    @Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$canEnterPose(Pose pose, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(((PoseCheck1201) this).lc$canEnterPose(pose));
    }
}
