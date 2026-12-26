package org.kylebeep.legacyconnector.v1_18_2.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.structures.OceanRuinStructure;

/** {@code OceanRuinConfiguration} of 1.14 to 1.18.2 (since 1.19 the structures {@code ocean_ruin_cold} and {@code ocean_ruin_warm} hold these values). */
public class OceanRuinConfiguration1182 implements FeatureConfiguration {
    public static final Codec<OceanRuinConfiguration1182> CODEC = RecordCodecBuilder.create(i -> i.group(
            OceanRuinStructure.Type.CODEC.fieldOf("biome_temp").forGetter(c -> c.biomeTemp),
            Codec.floatRange(0.0F, 1.0F).fieldOf("large_probability").forGetter(c -> c.largeProbability),
            Codec.floatRange(0.0F, 1.0F).fieldOf("cluster_probability").forGetter(c -> c.clusterProbability)
    ).apply(i, OceanRuinConfiguration1182::new));

    public final OceanRuinStructure.Type biomeTemp;
    public final float largeProbability;
    public final float clusterProbability;

    public OceanRuinConfiguration1182(OceanRuinStructure.Type biomeTemp, float largeProbability, float clusterProbability) {
        this.biomeTemp = biomeTemp;
        this.largeProbability = largeProbability;
        this.clusterProbability = clusterProbability;
    }

    /** 1.14 and 1.15's deserializer. */
    public static OceanRuinConfiguration1182 deserialize(Dynamic<?> dynamic) {
        return CODEC.parse(dynamic).getOrThrow(IllegalArgumentException::new);
    }
}
