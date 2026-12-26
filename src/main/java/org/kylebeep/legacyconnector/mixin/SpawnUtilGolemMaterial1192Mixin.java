package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.SpawnUtil;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Materials1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What a village's iron golem may be called onto: a mod block's old material counts ({@link Materials1192#refusesGolem}). */
@Mixin(SpawnUtil.class)
public abstract class SpawnUtilGolemMaterial1192Mixin {
    @WrapOperation(method = "moveToPossibleSpawnPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/SpawnUtil$Strategy;canSpawnOn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean legacyconnector$golemGround(SpawnUtil.Strategy strategy, ServerLevel level, BlockPos pos, BlockState state, BlockPos abovePos, BlockState above, Operation<Boolean> original) {
        return original.call(strategy, level, pos, state, abovePos, above) && (strategy != SpawnUtil.Strategy.LEGACY_IRON_GOLEM || !Materials1192.refusesGolem(state));
    }
}
