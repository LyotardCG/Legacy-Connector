package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Worldgen1144;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.FeatureDecorator1171;

/**
 * 1.13's {@code CompositeFeature} (a feature, its configuration, where it goes and how often), which 1.14 made a configured feature. A mod makes one or
 * extends it: {@code super(feature, config, placement, placementConfig)} becomes the constructor of a decorated configured feature.
 */
public final class Features1132 {
    private Features1132() {}

    private static ConfiguredFeature<?, ?> composite(Feature<?> feature, FeatureConfiguration config, FeatureDecorator1171<?> placement, DecoratorConfiguration1171 placementConfig) {
        return Worldgen1144.makeComposite(feature, config, placement, placementConfig);
    }

    /** The feature of the configured feature the composite is now. */
    public static Feature<?> compositeFeature(Feature<?> feature, FeatureConfiguration config, FeatureDecorator1171<?> placement, DecoratorConfiguration1171 placementConfig) {
        return composite(feature, config, placement, placementConfig).feature();
    }

    /** Its configuration. */
    public static FeatureConfiguration compositeConfig(Feature<?> feature, FeatureConfiguration config, FeatureDecorator1171<?> placement,
            DecoratorConfiguration1171 placementConfig) {
        return composite(feature, config, placement, placementConfig).config();
    }

    /** The configuration a composite's own {@code place} was called with ({@code composite}: the receiver the table's form hands over). */
    public static NoneFeatureConfiguration none(Object composite) {
        return NoneFeatureConfiguration.INSTANCE;
    }
}
