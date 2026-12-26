package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.kylebeep.legacyconnector.forge.compat.shape.WorldShapedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BlockCollisions skips the block under an entity's box edge unless its state is "large"; legacy world-dependent shapes must count. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateLargeCollisionMixin {
    @Shadow public abstract Block getBlock();

    @Inject(method = "hasLargeCollisionShape", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$worldShaped(CallbackInfoReturnable<Boolean> cir) {
        if (getBlock() instanceof WorldShapedBlock b && b.mcc$worldShaped()) cir.setReturnValue(true);
    }
}
