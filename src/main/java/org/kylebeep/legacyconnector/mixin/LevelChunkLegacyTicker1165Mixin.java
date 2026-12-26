package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BlockEntity1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Level1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.16.5 block entities ticked by implementing {@code ITickableTileEntity} (forward stage A1: {@code TickableBlockEntity1165}); 1.17 and later ask the
 * block for a ticker, which a 1.16 block never supplies. When the block gives none and the block entity is such a legacy ticking one, it gets the ticker
 * that calls its {@code tick()} ({@link BlockEntity1165#tickerFor}). Every other block entity gets what its block returns. Wrapped, not redirected, so
 * other mods' changes to the call still apply. A block entity a mod took out of 1.16's {@code tickableBlockEntities} gets no ticker until it is placed again
 * ({@link Level1165#tickerAllowed}); neither does one of a block its type does not list, which 1.16 never ticked ({@link BlockEntity1165#neverTicked}).
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkLegacyTicker1165Mixin {
    @WrapOperation(method = "updateBlockEntityTicker", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getTicker(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/entity/BlockEntityType;)Lnet/minecraft/world/level/block/entity/BlockEntityTicker;"))
    private BlockEntityTicker<?> legacyconnector$legacyTicker1165(BlockState state, Level level, BlockEntityType<?> type, Operation<BlockEntityTicker<?>> original,
            @Local(argsOnly = true) BlockEntity blockEntity) {
        if (BlockEntity1165.neverTicked(blockEntity.getType(), state)) return null;
        BlockEntityTicker<?> ticker = BlockEntity1165.tickerFor(original.call(state, level, type), blockEntity);
        return ticker != null && !Level1165.tickerAllowed(blockEntity) ? null : ticker;
    }

    /** 1.16 {@code setTileEntity}: a block entity placed again is ticked again, also one a mod took out of {@code tickableBlockEntities}. */
    @Inject(method = "addAndRegisterBlockEntity", at = @At("HEAD"), require = 0)
    private void legacyconnector$placed1165(BlockEntity blockEntity, CallbackInfo ci) {
        Level1165.placed(blockEntity);
    }
}
