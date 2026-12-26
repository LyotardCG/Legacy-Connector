package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PathContext1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A mob finds its way by the shape an old mod's block has where it stands (a shape made from its block entity), not by the one of an empty level ({@link PathContext1201}). */
@Mixin(BlockBehaviour.class)
public abstract class PathfindablePlace1201Mixin {
    @WrapOperation(method = "isPathfindable", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isCollisionShapeFullBlock(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"), require = 0)
    private boolean legacyconnector$askThePlace(BlockState state, BlockGetter empty, BlockPos zero, Operation<Boolean> original) {
        return PathContext1201.asksThePlace(state) ? original.call(state, PathContext1201.level(state), PathContext1201.pos(state)) : original.call(state, empty, zero);
    }
}
