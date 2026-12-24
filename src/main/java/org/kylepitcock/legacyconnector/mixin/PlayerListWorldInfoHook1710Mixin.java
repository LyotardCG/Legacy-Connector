package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesNet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coremod hook site (generic, {@code CoremodSitesNet.WORLD_INFO_SENT}): 1.7.10 coremods call a hook first thing when the server sends a player the
 * world info ({@code ServerConfigurationManager.updateTimeAndWeatherForPlayer}, 1.21's {@code PlayerList.sendLevelInfo}). A no-op without such a hook.
 */
@CoremodHook
@Mixin(PlayerList.class)
public abstract class PlayerListWorldInfoHook1710Mixin {
    @Inject(method = "sendLevelInfo", at = @At("HEAD"), require = 0)
    private void legacyconnector$coremod1710WorldInfoSent(ServerPlayer player, ServerLevel level, CallbackInfo ci) {
        if (CoremodSitesNet.WORLD_INFO_SENT.listed()) CoremodSitesNet.worldInfoSent(player, level);
    }
}
