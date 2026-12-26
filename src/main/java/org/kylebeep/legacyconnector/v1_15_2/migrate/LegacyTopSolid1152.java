package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import org.kylebeep.legacyconnector.v1_17_1.world.DecorationContext1171;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.FeatureDecorator1171;

/**
 * Minecraft 1.15's {@code CountTopSolidDecorator} (MCP {@code TopSolid}), which a mod extends: {@code count} positions spread over the chunk, on the
 * ocean floor. Also the arguments 1.15 gave any mod's {@code getPositions} (the level and the generator), read from 1.16's decoration context.
 */
public class LegacyTopSolid1152 extends FeatureDecorator1171<LegacyFrequency1152> {
    @SuppressWarnings("unchecked")
    public LegacyTopSolid1152(Function<Dynamic<?>, ? extends LegacyFrequency1152> deserializer) {
        super((Codec<LegacyFrequency1152>) Worldgen1152.codec(deserializer));
    }

    /** 1.13's constructor. */
    public LegacyTopSolid1152() {
        super((Codec<LegacyFrequency1152>) null);
    }

    /** The level of the chunk being decorated. */
    public static LevelAccessor level(DecorationContext1171 context) {
        return context.getLevel();
    }

    /** The generator of the chunk being decorated. */
    public static ChunkGenerator generator(DecorationContext1171 context) {
        return context.generator;
    }

    @Override
    public Stream<BlockPos> getPositions(DecorationContext1171 context, Random random, LegacyFrequency1152 config, BlockPos pos) {
        return getPositions(level(context), generator(context), random, config, pos);
    }

    /** 1.15's own shape, for a subclass's {@code super} call. */
    public Stream<BlockPos> getPositions(LevelAccessor level, ChunkGenerator generator, Random random, LegacyFrequency1152 config, BlockPos pos) {
        return IntStream.range(0, config.count).mapToObj(i -> {
            int x = random.nextInt(16) + pos.getX(), z = random.nextInt(16) + pos.getZ();
            return new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
        });
    }

    /** The erased form of it (1.15's bridge method). */
    public Stream<BlockPos> getPositions(LevelAccessor level, ChunkGenerator generator, Random random, DecoratorConfiguration1171 config, BlockPos pos) {
        return getPositions(level, generator, random, (LegacyFrequency1152) config, pos);
    }
}
