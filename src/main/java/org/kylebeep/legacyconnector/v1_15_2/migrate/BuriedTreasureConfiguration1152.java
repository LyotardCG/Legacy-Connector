package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** 1.14's and 1.15's {@code BuriedTreasureConfiguration}: the chance per chunk (1.16: the general probability configuration; since 1.18 the structure set's frequency). */
public class BuriedTreasureConfiguration1152 implements FeatureConfiguration {
    public static final Codec<BuriedTreasureConfiguration1152> CODEC =
            Codec.FLOAT.fieldOf("probability").orElse(0.0F).xmap(BuriedTreasureConfiguration1152::new, c -> c.probability).codec();

    public final float probability;

    public BuriedTreasureConfiguration1152(float probability) {
        this.probability = probability;
    }

    public static BuriedTreasureConfiguration1152 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }
}
