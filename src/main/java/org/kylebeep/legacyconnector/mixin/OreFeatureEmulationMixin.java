package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import org.kylebeep.legacyconnector.core.emulation.LegacyEmulation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Legacy emulation: the targets of ore features (any mod's ore configuration), see {@link LegacyEmulation#targets}. */
@Mixin(OreFeature.class)
public abstract class OreFeatureEmulationMixin {
    @ModifyExpressionValue(method = "doPlace", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
            target = "Lnet/minecraft/world/level/levelgen/feature/configurations/OreConfiguration;targetStates:Ljava/util/List;"), require = 0)
    private List<OreConfiguration.TargetBlockState> legacyconnector$targets(List<OreConfiguration.TargetBlockState> own, @Local(argsOnly = true) OreConfiguration config) {
        return LegacyEmulation.targets(config, own);
    }
}
