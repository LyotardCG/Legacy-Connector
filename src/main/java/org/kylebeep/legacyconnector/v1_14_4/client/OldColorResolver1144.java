package org.kylebeep.legacyconnector.v1_14_4.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;

/** 1.14's {@code BiomeColors.ColorResolver}: the colour of a biome at a position; 1.15 gives the x and z only. */
public interface OldColorResolver1144 extends ColorResolver {
    int getColor(Biome biome, BlockPos pos);

    @Override
    default int getColor(Biome biome, double x, double z) {
        return getColor(biome, BlockPos.containing(x, 0.0, z));
    }
}
