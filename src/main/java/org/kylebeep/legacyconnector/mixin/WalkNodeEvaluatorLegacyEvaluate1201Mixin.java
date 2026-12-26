package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyBlockPathEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1 asked {@code evaluateBlockPathType(level, mobPos, type)} for each block in the mob's box; a translated evaluator that overrides it
 * ({@link LegacyBlockPathEvaluator}, and {@code LegacyBlockPathEvaluator1192} with the door flags of 1.16 to 1.19.2) answers that block's type here. 1.21.1's own door and rail adjustment, which follows, leaves the types the
 * 1.20.1 method gives unchanged. APPROXIMATION: an override that answers a closed door, an open door or a rail itself still gets that adjustment.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorLegacyEvaluate1201Mixin extends net.minecraft.world.level.pathfinder.NodeEvaluator {
    @ModifyExpressionValue(method = "getPathTypeWithinMobBB", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/pathfinder/WalkNodeEvaluator;getPathType(Lnet/minecraft/world/level/pathfinder/PathfindingContext;III)Lnet/minecraft/world/level/pathfinder/PathType;"))
    private PathType legacyconnector$legacyEvaluate(PathType type, @Local(argsOnly = true) PathfindingContext context) {
        if ((Object) this instanceof org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyBlockPathEvaluator1192 older) {
            return this.mob == null ? type : older.evaluateBlockPathType(context.level(), this.canOpenDoors(), this.canPassDoors(), this.mob.blockPosition(), type);
        }
        if (!((Object) this instanceof LegacyBlockPathEvaluator legacy)) return type;
        // the evaluator's mob (NodeEvaluator.mob, set in prepare), whose position 1.20.1 passed
        return this.mob == null ? type : legacy.evaluateBlockPathType(context.level(), this.mob.blockPosition(), type);
    }
}
