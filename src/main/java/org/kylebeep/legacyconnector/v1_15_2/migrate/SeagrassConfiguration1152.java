package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.ProbabilityFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;

/**
 * 1.14's and 1.15's {@code SeagrassFeatureConfiguration}: how many plants a try places and how many of them are tall. Since 1.16 the feature places one
 * plant (it still picks its own spot, up to 7 blocks away), so the game's seagrass is run {@code count} times from the same spot.
 */
public class SeagrassConfiguration1152 implements FeatureConfiguration, Features1171.OwnFeatureForm {
    public static final Codec<SeagrassConfiguration1152> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("count").orElse(0).forGetter(c -> c.count),
            Codec.DOUBLE.fieldOf("tall_seagrass_probability").orElse(0.0D).forGetter(c -> c.tallSeagrassProbability)
    ).apply(i, SeagrassConfiguration1152::new));

    public final int count;
    public final double tallSeagrassProbability;

    public SeagrassConfiguration1152(int count, double tallSeagrassProbability) {
        this.count = count;
        this.tallSeagrassProbability = tallSeagrassProbability;
    }

    public static SeagrassConfiguration1152 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }

    @Override
    public ConfiguredFeature<?, ?> configured(Feature<?> feature) {
        if (feature != Feature.SEAGRASS) return null;
        if (count < 1) return new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE);
        var one = new ConfiguredFeature<>(Feature.SEAGRASS, new ProbabilityFeatureConfiguration((float) Math.clamp(tallSeagrassProbability, 0.0D, 1.0D)));
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(count, 0, 0, Holder.direct(new PlacedFeature(Holder.direct(one), List.of()))));
    }
}
