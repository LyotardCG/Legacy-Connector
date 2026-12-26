package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_15_2.migrate.OldLadders1152;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.14.4's {@code Entity.move} compared the block with the ladder where 1.21.1 asks {@code isStateClimbable}: the place a coremod patched to have other
 * climbable blocks heard. Applied only with a 1.14.4 mod ({@code LegacyMixinPlugin}).
 */
@Mixin(Entity.class)
public abstract class EntityLadderSteps1144Mixin {
    @Inject(method = "isStateClimbable", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$everyLadder(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (OldLadders1152.everyLadderSteps && !cir.getReturnValue() && OldLadders1152.steps(state, (Entity) (Object) this)) cir.setReturnValue(true);
    }
}
