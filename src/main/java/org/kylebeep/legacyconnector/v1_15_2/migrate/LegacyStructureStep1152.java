package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.ConfiguredStructureFeature1171;

/**
 * What 1.15's {@code structure.configured(config)} answered: a structure was a feature then, its configured form a {@code ConfiguredFeature} that mods
 * gave to {@code biome.addStructureStart} (where it starts) and to {@code biome.addFeature} (the step that builds the started pieces). 1.21.1 builds a
 * started structure's pieces itself, so this feature only carries the structure and places nothing ({@link Biomes1152} unwraps it).
 */
public final class LegacyStructureStep1152 extends Feature<NoneFeatureConfiguration> {
    final ConfiguredStructureFeature1171<?> structure;

    LegacyStructureStep1152(ConfiguredStructureFeature1171<?> structure) {
        super(NoneFeatureConfiguration.CODEC);
        this.structure = structure;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return false;
    }
}
