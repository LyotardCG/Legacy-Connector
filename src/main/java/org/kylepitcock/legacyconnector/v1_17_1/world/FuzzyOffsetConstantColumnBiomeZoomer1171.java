package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/** 1.16/1.17's {@code FuzzyOffsetConstantColumnBiomeZoomer}: the fuzzy offset zoom at y 0, one biome per column (1.16's overworld). */
public enum FuzzyOffsetConstantColumnBiomeZoomer1171 implements BiomeZoomer1171 {
    INSTANCE;

    @Override
    public Biome getBiome(long seed, int x, int y, int z, BiomeManager.NoiseBiomeSource source) {
        return FuzzyOffsetBiomeZoomer1171.INSTANCE.getBiome(seed, x, 0, z, source);
    }
}
