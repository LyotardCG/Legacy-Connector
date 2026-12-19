package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Suppresses vanilla {@code LocalPlayer.turn(double, double)} when a legacy mod is actively consuming raw mouse
 * deltas via {@link legacyconnector.v1_7_10.net.minecraft.util.MouseHelper#mouseXYChange()}. Running at the
 * {@code LocalPlayer.turn} call site lets {@link MouseHandler#turnPlayer} still drain {@code accumulatedDX/DY}
 * so the camera does not snap when the mod stops polling.
 */
@Mixin(MouseHandler.class)
public abstract class LegacyMouseHelperMixin {
    private static final java.util.function.BooleanSupplier AM2_REVERSE =
            () -> org.kylepitcock.legacyconnector.v1_7_10.compat.am2.Am2Camera.reverseMouse(net.minecraft.client.Minecraft.getInstance().player);
    // @Redirect, not @ModifyArgs: Mixin 0.8.5 on Forge cannot load the synthetic Args class (ClassNotFoundException Args$1)
    @Redirect(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void legacyconnector$suppressTurnWhenMouseHelperConsumed(net.minecraft.client.player.LocalPlayer player, double yaw, double pitch) {
        if (legacyconnector.v1_7_10.net.minecraft.util.MouseHelper.mcc$isConsumed()) player.turn(0.0D, 0.0D);
        // upstream Am2MouseMixin (@ModifyArgs, which Forge cannot load) on the same call: Ars Magica 2's reversed camera
        else if (AM2_REVERSE.getAsBoolean()) player.turn(-yaw, -pitch);
        else player.turn(yaw, pitch);
    }
}
