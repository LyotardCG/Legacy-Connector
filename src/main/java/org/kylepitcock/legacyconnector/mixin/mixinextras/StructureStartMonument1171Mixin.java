package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.OceanMonumentFeature1171;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A 1.16/1.17 mod's own ocean monument ({@link OceanMonumentFeature1171}) read back from a chunk gets its rooms built again, as 1.21.1 does for its
 * own monuments in {@code loadStaticStart} (the monument building saves without its rooms; 1.16's start rebuilt them in {@code placeInChunk}).
 */
@Mixin(StructureStart.class)
abstract class StructureStartMonument1171Mixin {
    @ModifyReturnValue(method = "loadStaticStart", at = @At("RETURN"))
    private static StructureStart legacyconnector$rebuildMonument(StructureStart start, @Local(argsOnly = true) long seed) {
        return OceanMonumentFeature1171.afterLoad(start, seed);
    }
}
