package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PathHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.20.1's flying evaluator asked {@code getBlockPathType(mob, pos)} whether a path can start at a block ({@link WalkNodeCacheLegacy1201Mixin}). */
@Mixin(value = FlyNodeEvaluator.class, priority = 100)
public abstract class FlyNodeStartLegacy1201Mixin {
    @WrapOperation(method = "canStartAt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/pathfinder/FlyNodeEvaluator;getCachedPathType(III)Lnet/minecraft/world/level/pathfinder/PathType;"), require = 0)
    private PathType legacyconnector$startType(FlyNodeEvaluator self, int x, int y, int z, Operation<PathType> original) {
        return PathHooks1201.typeHooked() ? PathHooks1201.blockPathType(self, x, y, z) : original.call(self, x, y, z);
    }
}
