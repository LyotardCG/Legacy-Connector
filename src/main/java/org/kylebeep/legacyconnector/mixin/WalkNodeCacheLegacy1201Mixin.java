package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PathHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's {@code WalkNodeEvaluator.getBlockPathType(mob, pos)} (the cached type of the mob's box at a block, an E row), and the cache for
 * {@link PathHooks1201}. 1.20.1 asked it for the start node and for whether a path can start at a block; it is asked there again when a mod hooks it.
 */
@Mixin(value = WalkNodeEvaluator.class, priority = 100)
public abstract class WalkNodeCacheLegacy1201Mixin implements PathHooks1201.Cached {
    @Shadow
    protected abstract PathType getCachedPathType(int x, int y, int z);

    @Override
    public PathType legacyconnector$cachedPathType(int x, int y, int z) {
        return this.getCachedPathType(x, y, z);
    }

    @Override
    public PathType legacyconnector$blockPathType(Mob mob, BlockPos pos) {
        return this.getBlockPathType(mob, pos);
    }

    private PathType getBlockPathType(Mob mob, BlockPos pos) {
        return this.getCachedPathType(pos.getX(), pos.getY(), pos.getZ());
    }

    @WrapOperation(method = {"getStartNode(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/pathfinder/Node;", "canStartAt"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/pathfinder/WalkNodeEvaluator;getCachedPathType(III)Lnet/minecraft/world/level/pathfinder/PathType;"), require = 0)
    private PathType legacyconnector$startType(WalkNodeEvaluator self, int x, int y, int z, Operation<PathType> original) {
        return PathHooks1201.typeHooked() ? PathHooks1201.blockPathType(self, x, y, z) : original.call(self, x, y, z);
    }
}
