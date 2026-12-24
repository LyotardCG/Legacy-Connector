package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/** 1.16/1.17's {@code FuzzyOffsetBiomeZoomer}: the fiddled 3D zoom, the one 1.21.1's {@link BiomeManager} still does. */
public enum FuzzyOffsetBiomeZoomer1171 implements BiomeZoomer1171 {
    INSTANCE;

    @Override
    public Biome getBiome(long seed, int x, int y, int z, BiomeManager.NoiseBiomeSource source) {
        return new BiomeManager(source, seed).getBiome(new BlockPos(x, y, z)).value();
    }
}
