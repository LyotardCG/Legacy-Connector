package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ForgeStepHeight1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Paths go up what the mob climbs ({@link ForgeStepHeight1201}, Forge's patch of {@code WalkNodeEvaluator}). */
@Mixin(WalkNodeEvaluator.class)
public abstract class PathStepHeight1201Mixin extends NodeEvaluator {
    @ModifyExpressionValue(method = {"getNeighbors", "getMobJumpHeight"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;maxUpStep()F"))
    private float legacyconnector$climbed(float step) {
        return ForgeStepHeight1201.climbed(mob, step);
    }
}
