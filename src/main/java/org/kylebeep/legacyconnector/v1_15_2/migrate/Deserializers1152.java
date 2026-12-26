package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.levelgen.feature.configurations.BlockPileConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.LayerConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomBooleanFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.ReplaceBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleRandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SpringConfiguration;
import org.kylebeep.legacyconnector.v1_16_5.migrate.SurfaceBuilderConfig1165;
import org.kylebeep.legacyconnector.v1_16_5.world.NoneCarverConfiguration1165;
import org.kylebeep.legacyconnector.v1_17_1.world.CarvingMaskDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.ChanceDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.ConfiguredDecorator1171;
import org.kylebeep.legacyconnector.v1_17_1.world.FrequencyWithExtraChanceDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.NoiseCountFactorDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.NoiseDependantDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.NoneDecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.RandomPatchConfiguration1171;

/**
 * The static {@code deserialize(Dynamic)} of 1.14's and 1.15's world generation configurations. A mod names it as the deserializer of its own feature,
 * decorator or surface builder ({@code super(NoPlacementConfig::deserialize)}), so the method has to exist even though 1.21.1 never reads one that a mod
 * configured in code; 1.16 replaced it by the {@code CODEC} of the same class, which reads here. The ones of the most used feature configurations are in
 * {@link Worldgen1152}.
 */
public final class Deserializers1152 {
    private Deserializers1152() {}

    private static <T> T parse(Codec<T> codec, Dynamic<?> dynamic) {
        return codec.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }

    /** 1.15 read a missing number as 0. */
    private static int number(Dynamic<?> dynamic, String key) {
        return dynamic.get(key).asInt(0);
    }

    public static NoneDecoratorConfiguration1171 noneDecorator(Dynamic<?> dynamic) {
        return parse(NoneDecoratorConfiguration1171.CODEC, dynamic);
    }

    public static ChanceDecoratorConfiguration1171 chanceDecorator(Dynamic<?> dynamic) {
        return parse(ChanceDecoratorConfiguration1171.CODEC, dynamic);
    }

    public static FrequencyWithExtraChanceDecoratorConfiguration1171 extraChanceDecorator(Dynamic<?> dynamic) {
        return parse(FrequencyWithExtraChanceDecoratorConfiguration1171.CODEC, dynamic);
    }

    public static NoiseCountFactorDecoratorConfiguration1171 noiseCountDecorator(Dynamic<?> dynamic) {
        return parse(NoiseCountFactorDecoratorConfiguration1171.CODEC, dynamic);
    }

    public static NoiseDependantDecoratorConfiguration1171 noiseDependantDecorator(Dynamic<?> dynamic) {
        return parse(NoiseDependantDecoratorConfiguration1171.CODEC, dynamic);
    }

    public static CarvingMaskDecoratorConfiguration1171 carvingMaskDecorator(Dynamic<?> dynamic) {
        return parse(CarvingMaskDecoratorConfiguration1171.CODEC, dynamic);
    }

    public static ConfiguredDecorator1171 configuredDecorator(Dynamic<?> dynamic) {
        return parse(ConfiguredDecorator1171.CODEC, dynamic);
    }

    public static RandomPatchConfiguration1171 randomPatch(Dynamic<?> dynamic) {
        return parse(RandomPatchConfiguration1171.CODEC, dynamic);
    }

    public static SurfaceBuilderConfig1165 surfaceBuilder(Dynamic<?> dynamic) {
        return parse(SurfaceBuilderConfig1165.CODEC, dynamic);
    }

    public static NoneCarverConfiguration1165 noneCarver(Dynamic<?> dynamic) {
        return parse(NoneCarverConfiguration1165.CODEC, dynamic);
    }

    public static BlockPileConfiguration blockPile(Dynamic<?> dynamic) {
        return parse(BlockPileConfiguration.CODEC, dynamic);
    }

    public static HugeMushroomFeatureConfiguration hugeMushroom(Dynamic<?> dynamic) {
        return parse(HugeMushroomFeatureConfiguration.CODEC, dynamic);
    }

    public static LayerConfiguration layer(Dynamic<?> dynamic) {
        return parse(LayerConfiguration.CODEC, dynamic);
    }

    public static RandomBooleanFeatureConfiguration randomBoolean(Dynamic<?> dynamic) {
        return parse(RandomBooleanFeatureConfiguration.CODEC, dynamic);
    }

    public static RandomFeatureConfiguration randomFeature(Dynamic<?> dynamic) {
        return parse(RandomFeatureConfiguration.CODEC, dynamic);
    }

    public static ReplaceBlockConfiguration replaceBlock(Dynamic<?> dynamic) {
        return parse(ReplaceBlockConfiguration.CODEC, dynamic);
    }

    public static SimpleBlockConfiguration simpleBlock(Dynamic<?> dynamic) {
        return parse(SimpleBlockConfiguration.CODEC, dynamic);
    }

    public static SimpleRandomFeatureConfiguration simpleRandom(Dynamic<?> dynamic) {
        return parse(SimpleRandomFeatureConfiguration.CODEC, dynamic);
    }

    public static SpringConfiguration spring(Dynamic<?> dynamic) {
        return parse(SpringConfiguration.CODEC, dynamic);
    }

    public static LegacyFrequency1152 frequency(Dynamic<?> dynamic) {
        return new LegacyFrequency1152(number(dynamic, "count"));
    }

    public static LegacyFrequencyChance1152 frequencyChance(Dynamic<?> dynamic) {
        return new LegacyFrequencyChance1152(number(dynamic, "count"), dynamic.get("chance").asFloat(0));
    }

    public static LegacyCountRange1152 countRange(Dynamic<?> dynamic) {
        return new LegacyCountRange1152(number(dynamic, "count"), number(dynamic, "bottom_offset"), number(dynamic, "top_offset"), number(dynamic, "maximum"));
    }

    public static LegacyChanceRange1152 chanceRange(Dynamic<?> dynamic) {
        return new LegacyChanceRange1152(dynamic.get("chance").asFloat(0), number(dynamic, "bottom_offset"), number(dynamic, "top_offset"), number(dynamic, "top"));
    }

    /** 1.15's {@code CountFeatureConfiguration}. */
    public static net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration count(Dynamic<?> dynamic) {
        return parse(net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration.CODEC, dynamic);
    }
}
