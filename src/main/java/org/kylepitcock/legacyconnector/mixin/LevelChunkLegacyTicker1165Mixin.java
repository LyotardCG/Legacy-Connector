package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.BlockEntity1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge 1.16.5 block entities ticked by implementing {@code ITickableTileEntity} (forward stage A1: {@code TickableBlockEntity1165}); 1.17 and later ask the
 * block for a ticker, which a 1.16 block never supplies. When the block gives none and the block entity is such a legacy ticking one, it gets the ticker
 * that calls its {@code tick()} ({@link BlockEntity1165#tickerFor}). Every other block entity gets what its block returns. Wrapped, not redirected, so
 * other mods' changes to the call still apply.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkLegacyTicker1165Mixin {
    @WrapOperation(method = "updateBlockEntityTicker", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getTicker(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/entity/BlockEntityType;)Lnet/minecraft/world/level/block/entity/BlockEntityTicker;"))
    private BlockEntityTicker<?> legacyconnector$legacyTicker1165(BlockState state, Level level, BlockEntityType<?> type, Operation<BlockEntityTicker<?>> original,
            @Local(argsOnly = true) BlockEntity blockEntity) {
        return BlockEntity1165.tickerFor(original.call(state, level, type), blockEntity);
    }
}
