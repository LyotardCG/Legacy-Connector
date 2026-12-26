package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.StructureFeature1171;

/**
 * The entry of a 1.14/1.15 structure in the feature registry: a structure was a feature until 1.16, so mods register theirs with
 * {@code ForgeRegistries.FEATURES}, which on 1.21.1 holds features only (a structure is a structure type). This feature holds the structure's place
 * there and places nothing; the structure itself joins the structure type registry under the same id once the mods have registered
 * ({@link LegacyStructures1152#registerStructures}), and a registry object of the entry answers the structure ({@link LegacyStructures1152#unwrap}).
 */
public final class LegacyStructureEntry1152 extends Feature<NoneFeatureConfiguration> {
    final StructureFeature1171<?> structure;

    LegacyStructureEntry1152(StructureFeature1171<?> structure) {
        super(NoneFeatureConfiguration.CODEC);
        this.structure = structure;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return false;
    }
}
