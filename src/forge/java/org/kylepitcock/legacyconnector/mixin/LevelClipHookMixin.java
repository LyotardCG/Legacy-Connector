package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesCollision;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Upstream's BlockGetterClipHookMixin: this Mixin version cannot inject into an interface, so the level overrides the interface's method instead. It
 * also breaks a call of {@code BlockGetter.super}, so the interface's own method runs on a view of the level that does not override it.
 */
@Mixin(value = Level.class, priority = 1100)
public abstract class LevelClipHookMixin implements LevelAccessor {
    @Override
    public BlockHitResult clip(ClipContext context) {
        // 1.12's World.rayTraceBlocks: a NaN coordinate hits nothing (the modern walk never ends on one, and generates chunks on its way)
        Vec3 from = context.getFrom(), to = context.getTo();
        if (!Double.isFinite(from.lengthSqr()) || !Double.isFinite(to.lengthSqr())) return BlockHitResult.miss(to, Direction.UP, BlockPos.containing(from));
        Level level = (Level) (Object) this;
        BlockHitResult hit = new BlockGetter() {
            @Override
            public BlockEntity getBlockEntity(BlockPos pos) {
                return level.getBlockEntity(pos);
            }

            @Override
            public BlockState getBlockState(BlockPos pos) {
                return level.getBlockState(pos);
            }

            @Override
            public FluidState getFluidState(BlockPos pos) {
                return level.getFluidState(pos);
            }

            @Override
            public int getHeight() {
                return level.getHeight();
            }

            @Override
            public int getMinBuildHeight() {
                return level.getMinBuildHeight();
            }
        }.clip(context);
        return CoremodSitesCollision.RAY_RESULT.listed() ? CoremodSitesCollision.clip(level, context, hit) : hit;
    }
}
