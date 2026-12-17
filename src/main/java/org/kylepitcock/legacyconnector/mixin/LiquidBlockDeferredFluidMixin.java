package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.block.LiquidBlock;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LiquidBlocks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A liquid block a legacy mod built from a fluid supplier that did not answer yet: it waits for the fluid ({@link LiquidBlocks1201}). */
@Mixin(LiquidBlock.class)
public abstract class LiquidBlockDeferredFluidMixin {
    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void legacyconnector$deferredFluid(CallbackInfo ci) {
        LiquidBlocks1201.constructed((LiquidBlock) (Object) this);
    }
}
