package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.kylebeep.legacyconnector.v1_15_2.migrate.BiomeConfigs1152;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;

/**
 * Stands in for 1.14's {@code HugeMushroomFeatureConfig}: only whether a player grew the mushroom ({@code planted}); its blocks and size were the
 * feature's own. The game's two features get the configuration 1.15 gave them, a mod's own feature reads this one.
 */
public class HugeMushroomConfiguration1144 implements FeatureConfiguration, Features1171.OwnFeatureForm {
    public static final Codec<HugeMushroomConfiguration1144> CODEC = Codec.BOOL.optionalFieldOf("planted", false)
            .xmap(HugeMushroomConfiguration1144::new, c -> c.planted).codec();

    public final boolean planted;

    public HugeMushroomConfiguration1144(boolean planted) {
        this.planted = planted;
    }

    public static HugeMushroomConfiguration1144 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }

    @Override
    public ConfiguredFeature<?, ?> configured(Feature<?> feature) {
        if (feature == Feature.HUGE_RED_MUSHROOM) return new ConfiguredFeature<>(Feature.HUGE_RED_MUSHROOM, BiomeConfigs1152.mushroom("HUGE_RED_MUSHROOM_CONFIG"));
        if (feature == Feature.HUGE_BROWN_MUSHROOM) return new ConfiguredFeature<>(Feature.HUGE_BROWN_MUSHROOM, BiomeConfigs1152.mushroom("HUGE_BROWN_MUSHROOM_CONFIG"));
        return null;
    }
}
