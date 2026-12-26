package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;

/** 1.15's {@code ChunkGeneratorFactory} (MCP {@code IChunkGeneratorFactory}). */
@FunctionalInterface
public interface LegacyGeneratorFactory1152<C extends LegacyGeneratorSettings1152, T extends ChunkGenerator> {
    T create(Level level, BiomeSource source, C settings);
}
