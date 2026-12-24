package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/** 1.16/1.17's {@code NearestNeighborBiomeZoomer}: the biome of the quarter cell the block lies in. */
public enum NearestNeighborBiomeZoomer1171 implements BiomeZoomer1171 {
    INSTANCE;

    @Override
    public Biome getBiome(long seed, int x, int y, int z, BiomeManager.NoiseBiomeSource source) {
        return source.getNoiseBiome(x >> 2, y >> 2, z >> 2).value();
    }
}
