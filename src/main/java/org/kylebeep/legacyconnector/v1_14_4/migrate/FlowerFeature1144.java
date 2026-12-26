package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Misc1152;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Worldgen1152;
import org.kylebeep.legacyconnector.v1_17_1.world.AbstractFlowerFeature1171;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182;

/**
 * Stands in for 1.14's {@code FlowerFeature}: a mod names the flower ({@link #getRandomFlower(Random, BlockPos)}) and the feature sets 64 of them around the
 * spot. 1.15 gave the class a configuration and asked for the count, the place and a check as well, which a 1.14 subclass does not have.
 */
public abstract class FlowerFeature1144 extends AbstractFlowerFeature1171<NoneFeatureConfiguration> {
    @SuppressWarnings("unchecked")
    public FlowerFeature1144(Function<?, ?> deserializer) {
        super((Codec<NoneFeatureConfiguration>) Worldgen1152.codec(deserializer));
    }

    FlowerFeature1144(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    public abstract BlockState getRandomFlower(Random random, BlockPos pos);

    /** 1.14's {@code flower.place(level, generator, random, pos, config)}, also as a subclass's super call. */
    public boolean place(LevelAccessor level, ChunkGenerator generator, Random random, BlockPos pos, NoneFeatureConfiguration config) {
        return super.place(new FeaturePlaceContext<>(Optional.empty(), Misc1152.genLevel(level), generator, Random1182.source(random), pos,
                config == null ? NoneFeatureConfiguration.INSTANCE : config));
    }

    public boolean place(LevelAccessor level, ChunkGenerator generator, Random random, BlockPos pos, FeatureConfiguration config) {
        return place(level, generator, random, pos, NoneFeatureConfiguration.INSTANCE);
    }

    @Override
    public boolean isValid(LevelAccessor level, BlockPos pos, NoneFeatureConfiguration config) {
        return true;
    }

    @Override
    public int getCount(NoneFeatureConfiguration config) {
        return 64;
    }

    @Override
    public BlockPos getPos(Random random, BlockPos pos, NoneFeatureConfiguration config) {
        return pos.offset(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
    }

    @Override
    public BlockState getRandomFlower(Random random, BlockPos pos, NoneFeatureConfiguration config) {
        return getRandomFlower(random, pos);
    }
}
