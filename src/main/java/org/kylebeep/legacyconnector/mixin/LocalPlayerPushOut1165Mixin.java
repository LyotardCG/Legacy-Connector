package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.common.NeoForge;
import org.kylebeep.legacyconnector.v1_16_5.client.PushOutOfBlocksEvent1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge 28 to 36 asked mods once a tick before pushing the local player out of blocks. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerPushOut1165Mixin {
    @Unique
    private int legacyconnector$pushAsked = -1;
    @Unique
    private boolean legacyconnector$pushStopped;

    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$pushOutOfBlocks(double x, double z, CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (legacyconnector$pushAsked != self.tickCount) {
            legacyconnector$pushAsked = self.tickCount;
            legacyconnector$pushStopped = NeoForge.EVENT_BUS.post(new PushOutOfBlocksEvent1165(self)).isCanceled();
        }
        if (legacyconnector$pushStopped) ci.cancel();
    }
}
