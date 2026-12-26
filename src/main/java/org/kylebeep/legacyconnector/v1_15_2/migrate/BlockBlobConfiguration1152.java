package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;

/**
 * 1.14's and 1.15's {@code BlockBlobConfiguration}: the block of a forest rock and its start radius. Vanilla used the radius 0, which 1.16 made fixed; a
 * rock with another radius gets the game's size.
 */
public class BlockBlobConfiguration1152 implements FeatureConfiguration, Features1171.OwnFeatureForm {
    public static final Codec<BlockBlobConfiguration1152> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").orElseGet(Blocks.AIR::defaultBlockState).forGetter(c -> c.state),
            Codec.INT.fieldOf("start_radius").orElse(0).forGetter(c -> c.startRadius)
    ).apply(i, BlockBlobConfiguration1152::new));

    public final BlockState state;
    public final int startRadius;

    public BlockBlobConfiguration1152(BlockState state, int startRadius) {
        this.state = state;
        this.startRadius = startRadius;
    }

    public static BlockBlobConfiguration1152 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }

    @Override
    public ConfiguredFeature<?, ?> configured(Feature<?> feature) {
        return feature == Feature.FOREST_ROCK ? new ConfiguredFeature<>(Feature.FOREST_ROCK, new BlockStateConfiguration(state)) : null;
    }
}
