package org.kylebeep.legacyconnector.mixin;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_7_10.bridge.FenceJoin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A fence of the game joins an old mod's fence as the old game's fence did ({@link FenceJoin}). */
@Mixin(FenceBlock.class)
public abstract class LegacyFenceJoinMixin {
    @Inject(method = "isSameFence", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$oldFence(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        Boolean joins = FenceJoin.joins(((Block) (Object) this).defaultBlockState().is(BlockTags.WOODEN_FENCES), state);
        if (joins != null) cir.setReturnValue(joins);
    }
}
