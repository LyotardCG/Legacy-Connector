package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesNet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coremod hook site (generic, {@code CoremodSitesNet.Client.RESPAWN}): 1.7.10 coremods call a hook first thing when the local player asks to
 * respawn ({@code EntityClientPlayerMP.respawnPlayer}, 1.21's {@code LocalPlayer.respawn}). A no-op without such a hook.
 */
@CoremodHook
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerRespawnHook1710Mixin {
    @Inject(method = "respawn", at = @At("HEAD"), require = 0)
    private void legacyconnector$coremod1710Respawn(CallbackInfo ci) {
        if (CoremodSitesNet.Client.RESPAWN.listed()) CoremodSitesNet.Client.respawning((LocalPlayer) (Object) this);
    }
}
