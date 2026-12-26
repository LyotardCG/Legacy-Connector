package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.world.level.levelgen.feature.ScatteredOreFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import org.kylebeep.legacyconnector.core.emulation.LegacyEmulation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Legacy emulation: the targets of scattered ore features, see {@link LegacyEmulation#targets}. */
@Mixin(ScatteredOreFeature.class)
public abstract class ScatteredOreFeatureEmulationMixin {
    @WrapOperation(method = "place", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
            target = "Lnet/minecraft/world/level/levelgen/feature/configurations/OreConfiguration;targetStates:Ljava/util/List;"), require = 0)
    private List<OreConfiguration.TargetBlockState> legacyconnector$targets(OreConfiguration config, Operation<List<OreConfiguration.TargetBlockState>> original) {
        return LegacyEmulation.targets(config, original.call(config));
    }
}
