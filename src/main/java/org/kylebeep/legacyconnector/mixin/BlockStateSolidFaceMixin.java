package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.SolidFaces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game's question "can something be attached to this face" for a legacy block that answers {@code isSideSolid} or {@code canPlaceTorchOnTop} itself.
 * No event or block method carries it: the answer comes from the state's shape, cached without a world. One type check for a face the shape does not support.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateSolidFaceMixin {
    @Inject(method = "isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/SupportType;)Z",
            at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$solidFace(BlockGetter level, BlockPos pos, Direction face, SupportType type, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        BlockState state = (BlockState) (Object) this;
        if (state.getBlock() instanceof SolidFaces f && f.mcc$supports(state, level, pos, face, type)) cir.setReturnValue(true);
    }
}
