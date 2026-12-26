package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.kylebeep.legacyconnector.v1_12_2.bridge.LegacySpawn1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Where players appear: how far from the spawn point in an overworld of a 1.7.10 or 1.12.2 world type ({@code WorldType.getSpawnFuzz}; a skyblock wants its
 * island), and the place a legacy world provider or dimension picks itself.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerSpawnFuzzLegacyMixin {
    @Inject(method = "fudgeSpawnLocation", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$providerSpot(ServerLevel level, CallbackInfo ci) {
        BlockPos spot = LegacySpawn1122.playerSpot(level, (ServerPlayer) (Object) this);
        if (spot == null) return;
        ((ServerPlayer) (Object) this).moveTo(spot, 0.0F, 0.0F);
        ci.cancel();
    }

    @ModifyExpressionValue(method = "fudgeSpawnLocation", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getSpawnRadius(Lnet/minecraft/server/level/ServerLevel;)I"), require = 0)
    private int legacyconnector$typeSpawnFuzz(int radius, @Local(argsOnly = true) ServerLevel level) {
        return LegacySpawn1122.radius(level, radius);
    }
}
