package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.kylebeep.legacyconnector.v1_19_2.client.SprintTime1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@code LocalPlayer.sprintTime} up to 1.19.2: the ticks since the player last started or stopped sprinting ({@link SprintTime1192}). */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSprintTime1192Mixin implements SprintTime1192 {
    @Unique
    private int legacyconnector$sprintTime;
    @Unique
    private boolean legacyconnector$wasSprinting;

    @Inject(method = "aiStep", at = @At("HEAD"), require = 0)
    private void legacyconnector$countSprintTime(CallbackInfo ci) {
        legacyconnector$sprintTime = legacyconnector$getSprintTime() + 1;
        legacyconnector$wasSprinting = ((LocalPlayer) (Object) this).isSprinting();
    }

    @Override
    public int legacyconnector$getSprintTime() {
        return ((LocalPlayer) (Object) this).isSprinting() == legacyconnector$wasSprinting ? legacyconnector$sprintTime : 0;
    }

    @Override
    public void legacyconnector$setSprintTime(int ticks) {
        legacyconnector$sprintTime = ticks;
        legacyconnector$wasSprinting = ((LocalPlayer) (Object) this).isSprinting();
    }
}
