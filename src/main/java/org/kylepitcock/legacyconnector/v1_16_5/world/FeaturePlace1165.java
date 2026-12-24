package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Forward stage A1: the five arguments of 1.16's {@code Feature.place(level, generator, random, origin, config)}, read back from the
 * {@code FeaturePlaceContext} 1.17 put them in. A mod's injection into the 1.16 method of any feature gets them through a wrapper handler
 * ({@code TargetRemap.featurePlace} in the loader).
 */
public final class FeaturePlace1165 {
    private FeaturePlace1165() {}

    public static WorldGenLevel level(FeaturePlaceContext<?> context) {
        return context.level();
    }

    public static ChunkGenerator chunkGenerator(FeaturePlaceContext<?> context) {
        return context.chunkGenerator();
    }

    public static RandomSource random(FeaturePlaceContext<?> context) {
        return context.random();
    }

    /** The context's random as the {@code java.util.Random} a 1.16 handler takes (draws go to the context's random). */
    public static Random javaRandom(FeaturePlaceContext<?> context) {
        return org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182.random(context.random());
    }

    public static BlockPos origin(FeaturePlaceContext<?> context) {
        return context.origin();
    }

    /** The feature's configuration; the wrapper casts it to the handler's configuration type. */
    public static Object config(FeaturePlaceContext<?> context) {
        return context.config();
    }
}
