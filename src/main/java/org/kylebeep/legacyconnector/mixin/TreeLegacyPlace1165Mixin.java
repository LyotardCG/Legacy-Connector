package org.kylebeep.legacyconnector.mixin;

import java.lang.invoke.MethodHandle;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.kylebeep.legacyconnector.v1_16_5.world.Trees1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A 1.16 mod's tree feature that extends the game's {@code TreeFeature} and overrides 1.16's {@code doPlace(level, random, pos, logs, leaves, box,
 * config)} (Biomes O' Plenty's trees: its own shapes and blocks) grows its own tree: 1.21.1's {@code place} is final and its {@code doPlace} private
 * and reshaped, so without this the game grows its own tree from the configuration instead (oaks in BOP's redwood forest). The 1.16 override runs and
 * 1.16's steps after it follow ({@link Trees1165#placeLegacy}); every other tree feature is untouched.
 */
@Mixin(TreeFeature.class)
public abstract class TreeLegacyPlace1165Mixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyDoPlace(FeaturePlaceContext<TreeConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        MethodHandle doPlace = Trees1165.legacyDoPlace(getClass());
        if (doPlace != null) cir.setReturnValue(Trees1165.placeLegacy((TreeFeature) (Object) this, doPlace, context));
    }
}
