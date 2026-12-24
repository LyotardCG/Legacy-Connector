package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/**
 * 1.16/1.17's {@code BiomeZoomer} (forward stage A2): how a dimension read the biome of a block from the quarter-cell biome noise. 1.18 dropped the
 * choice: 1.21.1's {@link BiomeManager} always uses the fuzzy offset zoom ({@link FuzzyOffsetBiomeZoomer1171}). Mods name a zoomer when they make a
 * dimension type, build a biome manager, or read a biome the way a dimension would ({@code zoomer.getBiome(seed, x, y, z, source)}); the stand-ins answer
 * as 1.16's did. A dimension type keeps the zoomer it was given ({@code DimensionTypes1165.biomeZoomer}), but the game zooms with the fuzzy offset.
 */
public interface BiomeZoomer1171 {
    /** 1.16's {@code getBiome(seed, x, y, z, source)}: the biome at block (x, y, z); {@code seed} is the obfuscated zoom seed. */
    Biome getBiome(long seed, int x, int y, int z, BiomeManager.NoiseBiomeSource source);
}
