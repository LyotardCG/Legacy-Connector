package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockCore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.12.2 Forge's {@code Block.canBeReplacedByLeaves}: trees asked the block in their way (a mod's invisible light block lets them grow through it). 1.21.1
 * asks the {@code replaceable_by_trees} and leaves tags, which no 1.12.2 mod fills. A hosted block whose class overrides the hook answers itself; every
 * other block keeps the tags. The same for 1.16.5: {@link TreeReplace1165Mixin}.
 */
@Mixin(TreeFeature.class)
public abstract class TreeReplace1122Mixin {
    @Inject(method = {"validTreePos", "isAirOrLeaves"}, at = @At("RETURN"), cancellable = true, require = 0)
    private static void legacyconnector$legacyLeavesReplaceable1122(LevelSimulatedReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Boolean own = Legacy1122BlockCore.mcc$leavesReplaceable(level, pos);
        if (own != null) cir.setReturnValue(own);
    }
}
