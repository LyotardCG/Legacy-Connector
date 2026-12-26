package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import org.kylebeep.legacyconnector.v1_12_2.dimension.DimensionLooks1122;
import org.kylebeep.legacyconnector.v1_7_10.dimension.DimensionLooks1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The sky's dark lower half begins at y 63 unless the level is flat; 1.7.10 and 1.12.2 asked the dimension's provider ({@code getHorizon}). */
@Mixin(targets = "net.minecraft.client.multiplayer.ClientLevel$ClientLevelData")
public abstract class ClientLevelHorizonLegacyMixin {
    @Inject(method = "getHorizonHeight", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$askProvider(LevelHeightAccessor access, CallbackInfoReturnable<Double> cir) {
        if (!(access instanceof ClientLevel level)) return;
        Double own = DimensionLooks1122.horizon(level);
        if (own == null) own = DimensionLooks1710.horizon(level);
        if (own != null) cir.setReturnValue(own);
    }
}
