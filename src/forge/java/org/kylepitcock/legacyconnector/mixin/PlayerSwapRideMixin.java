package org.kylepitcock.legacyconnector.mixin;

import org.kylepitcock.legacyconnector.core.swap.ClassSwaps;
import org.kylepitcock.legacyconnector.core.swap.PlayerSwapRuntime;
import org.kylepitcock.legacyconnector.core.swap.SwapSlot;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@CoremodHook
/** 1.20.1: ServerPlayer does not override rideTick, so the swap of PlayerSwapServerMixin hooks Player's. */
@Mixin(net.minecraft.world.entity.player.Player.class)
public abstract class PlayerSwapRideMixin {
    @Inject(method = "rideTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$swapRideTick(CallbackInfo ci) {
        if (!((Object) this instanceof net.minecraft.server.level.ServerPlayer)) return;
        if (ClassSwaps.ACTIVE && PlayerSwapRuntime.wants(this, SwapSlot.RIDE)
                && PlayerSwapRuntime.call(this, SwapSlot.RIDE, null, null, null) != PlayerSwapRuntime.NOT_HANDLED) ci.cancel();
    }
}
