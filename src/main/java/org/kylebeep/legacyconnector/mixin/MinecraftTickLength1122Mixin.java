package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Timer;
import org.kylebeep.legacyconnector.mixinplugin.ReportUnapplied;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The length of a client tick follows what a 1.12.2 or older mod wrote into {@code Minecraft.timer} ({@code tickLength}, {@code timerSpeed},
 * {@code ticksPerSecond}): slow motion, tick rate changers, a paused replay. Nothing written: the game's own value; not applied: a warning at the title screen.
 */
@ReportUnapplied
@Mixin(Timer.class)
public abstract class MinecraftTickLength1122Mixin {
    @ModifyExpressionValue(method = "advanceTime", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Timer;msPerTick:F"))
    private float legacyconnector$legacyTimer(float millis) {
        return legacyconnector.v1_12_2.net.minecraft.util.Timer.mcc$clientTickLength(millis);
    }
}
