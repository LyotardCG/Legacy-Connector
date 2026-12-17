package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** 1.17.1's {@code StructureFeature.StructureStartFactory}: makes the start of a structure in a chunk. */
@FunctionalInterface
public interface StructureStartFactory1171<C extends FeatureConfiguration> {
    StructureStart1171<C> create(StructureFeature1171<C> feature, ChunkPos chunk, int references, long seed);
}
