package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import java.util.List;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.kylebeep.legacyconnector.v1_16_5.world.FeatureConfigs1165;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;
import org.kylebeep.legacyconnector.v1_17_1.world.IcePatchFeature1171;

/**
 * 1.14's and 1.15's {@code FeatureRadiusConfiguration}, the configuration of the ice patch: packed ice in the soil, snow and ice around, 2 to
 * {@code radius + 1} blocks wide and one up and down. 1.16 wrote the same as a disk.
 */
public class FeatureRadiusConfiguration1152 implements FeatureConfiguration, Features1171.OwnFeatureForm {
    public static final Codec<FeatureRadiusConfiguration1152> CODEC =
            Codec.INT.fieldOf("radius").orElse(0).xmap(FeatureRadiusConfiguration1152::new, c -> c.radius).codec();

    public final int radius;

    public FeatureRadiusConfiguration1152(int radius) {
        this.radius = radius;
    }

    public static FeatureRadiusConfiguration1152 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }

    @Override
    public ConfiguredFeature<?, ?> configured(Feature<?> feature) {
        if (feature != IcePatchFeature1171.INSTANCE) return null;
        return new ConfiguredFeature<>(IcePatchFeature1171.INSTANCE, FeatureConfigs1165.disk(Blocks.PACKED_ICE.defaultBlockState(), UniformInt.of(2, Math.clamp(radius + 1, 2, 8)), 1,
                List.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.MYCELIUM, Blocks.SNOW_BLOCK, Blocks.ICE).stream()
                        .map(Block::defaultBlockState).toList()));
    }
}
