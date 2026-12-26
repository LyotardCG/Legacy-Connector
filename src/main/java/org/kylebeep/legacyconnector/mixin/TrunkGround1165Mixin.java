package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import org.kylebeep.legacyconnector.v1_16_5.world.TreeGround1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The trunk of a 1.16 mod's tree leaves the mod's own soil below it ({@link TreeGround1165#keepsGround}). */
@Mixin(TrunkPlacer.class)
public abstract class TrunkGround1165Mixin {
    @WrapOperation(method = "setDirtAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/trunkplacers/TrunkPlacer;isDirt("
            + "Lnet/minecraft/world/level/LevelSimulatedReader;Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean legacyconnector$modSoil(LevelSimulatedReader level, BlockPos pos, Operation<Boolean> original, @Local(argsOnly = true) TreeConfiguration config) {
        return original.call(level, pos) || TreeGround1165.keepsGround(config, level, pos);
    }
}
