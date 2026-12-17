package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import com.google.common.collect.ImmutableMap;

import java.util.HashMap;
import java.util.Map;

/**
 * 1.17.1's {@code StructureSettings}: the placement grid of each structure feature. Mods add theirs to {@link #DEFAULTS} (replacing the map); 1.21.1
 * places a structure through its structure set, which the layer writes from these grids ({@link Structures1171}). The settings of one generator
 * ({@code generator.getSettings()}) are one shared instance here: what a mod puts into them after the world loaded no longer changes the placement.
 */
public class StructureSettings1171 {
    public static ImmutableMap<StructureFeature1171<?>, StructureFeatureConfiguration1171> DEFAULTS = ImmutableMap.of();

    public Map<StructureFeature1171<?>, StructureFeatureConfiguration1171> structureConfig;

    public StructureSettings1171(boolean withStronghold) {
        this.structureConfig = new HashMap<>(DEFAULTS);
    }

    public StructureSettings1171(Map<StructureFeature1171<?>, StructureFeatureConfiguration1171> structureConfig) {
        this.structureConfig = new HashMap<>(structureConfig);
    }

    public Map<StructureFeature1171<?>, StructureFeatureConfiguration1171> structureConfig() {
        return structureConfig;
    }

    public StructureFeatureConfiguration1171 getConfig(StructureFeature1171<?> feature) {
        return structureConfig.get(feature);
    }
}
