package org.kylebeep.legacyconnector.v1_18_2.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;

/**
 * {@code MineshaftConfiguration} of 1.14 to 1.18.2: the chance per chunk and the wood. 1.19 made the wood part of the structure ({@code mineshaft},
 * {@code mineshaft_mesa}) and the chance part of its structure set.
 */
public class MineshaftConfiguration1182 implements FeatureConfiguration {
    public static final Codec<MineshaftConfiguration1182> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("probability").forGetter(c -> c.probability),
            MineshaftStructure.Type.CODEC.fieldOf("type").forGetter(c -> c.type)
    ).apply(i, MineshaftConfiguration1182::new));

    public final float probability;
    public final MineshaftStructure.Type type;

    public MineshaftConfiguration1182(float probability, MineshaftStructure.Type type) {
        this.probability = probability;
        this.type = type;
    }

    /** 1.14 and 1.15 took a double. */
    public MineshaftConfiguration1182(double probability, MineshaftStructure.Type type) {
        this((float) probability, type);
    }

    /** 1.14 and 1.15's deserializer. */
    public static MineshaftConfiguration1182 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }
}
