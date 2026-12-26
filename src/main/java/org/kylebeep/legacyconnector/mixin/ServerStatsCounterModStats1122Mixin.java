package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import org.kylebeep.legacyconnector.v1_12_2.entity.ModStats1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.12.2's statistics packet held mods' own statistics too (see {@link ModStats1122}). */
@Mixin(ServerStatsCounter.class)
public abstract class ServerStatsCounterModStats1122Mixin {
    @Inject(method = "sendStats", at = @At("RETURN"), require = 0)
    private void legacyconnector$modStats(ServerPlayer player, CallbackInfo ci) {
        ModStats1122.sent(player);
    }
}
