package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.List;
import java.util.stream.Stream;

/**
 * 1.17's decorated feature ({@code Feature.DECORATED}, what {@code configuredFeature.decorated(...)} and its shortcuts made): a configured feature placed at
 * the positions of placement modifiers. 1.18 split this into placed features; a 1.17 mod still keeps and registers its decorated features as configured
 * features, so this is a feature of the layer ({@code legacyconnector:decorated_1171}) whose configuration is the inner feature and the modifiers, and
 * which runs them as 1.21.1's placed feature does. A biome gets it as a placed feature with the modifiers ({@link Features1171#placed}).
 */
public final class DecoratedFeature1171 extends Feature<DecoratedFeature1171.Config> {
    public static final DecoratedFeature1171 INSTANCE = new DecoratedFeature1171();

    public record Config(Holder<ConfiguredFeature<?, ?>> feature, List<PlacementModifier> placement) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                ConfiguredFeature.CODEC.fieldOf("feature").forGetter(Config::feature),
                PlacementModifier.CODEC.listOf().fieldOf("placement").forGetter(Config::placement)).apply(i, Config::new));

        @Override
        public Stream<ConfiguredFeature<?, ?>> getFeatures() {
            return feature.value().getFeatures();
        }
    }

    private DecoratedFeature1171() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        Config c = context.config();
        return new PlacedFeature(c.feature(), c.placement()).place(context.level(), context.chunkGenerator(), context.random(), context.origin());
    }
}
