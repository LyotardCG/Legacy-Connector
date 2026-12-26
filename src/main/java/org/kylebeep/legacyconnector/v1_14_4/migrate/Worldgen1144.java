package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.FeatureDecorator1171;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;

/** 1.14's {@code Biome.makeComposite} (MCP {@code createDecoratedFeature}), which 1.15 replaced by the chained form (forward/1.14.4/mc-calls.tsv). */
public final class Worldgen1144 {
    private Worldgen1144() {}

    /** {@code Biome.makeComposite(feature, config, decorator, decoratorConfig)} = 1.15's {@code feature.configured(config).decorated(decorator.configured(decoratorConfig))}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ConfiguredFeature<?, ?> makeComposite(Object structureOrFeature, FeatureConfiguration config, FeatureDecorator1171<?> decorator,
            DecoratorConfiguration1171 decoratorConfig) {
        // a structure was a feature: the step that builds its started pieces
        if (structureOrFeature instanceof org.kylebeep.legacyconnector.v1_17_1.world.structure.StructureFeature1171 structure) {
            return org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152.configuredStructure(structure, config);
        }
        Feature<?> feature = (Feature<?>) structureOrFeature;
        return Features1171.decorated(Features1171.configured(feature, config), ((FeatureDecorator1171) decorator).configured(decoratorConfig));
    }

    /** {@code new ChestBlock(properties)}: 1.15 added the chest's block entity type, which 1.14 fixed as the vanilla chest's. */
    public static java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<? extends net.minecraft.world.level.block.entity.ChestBlockEntity>> chestType() {
        return () -> net.minecraft.world.level.block.entity.BlockEntityType.CHEST;
    }

    /** 1.14's {@code SimpleRandomFeatureConfig(features, configurations)}: one of the features, each as likely. */
    public static net.minecraft.world.level.levelgen.feature.configurations.SimpleRandomFeatureConfiguration simpleRandom(
            net.minecraft.world.level.levelgen.feature.Feature<?>[] features,
            net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration[] configurations) {
        java.util.List<Object> configured = new java.util.ArrayList<>();
        for (int i = 0; i < features.length; i++) {
            configured.add(org.kylebeep.legacyconnector.v1_17_1.world.Features1171.configured(features[i], configurations[i]));
        }
        return org.kylebeep.legacyconnector.v1_16_5.world.FeatureConfigs1165.simpleRandom(configured);
    }
}
