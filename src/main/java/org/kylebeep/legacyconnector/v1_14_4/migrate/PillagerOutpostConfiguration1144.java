package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Stands in for 1.14's {@code PillagerOutpostConfiguration}; the outpost's own placement has the probability now. */
public class PillagerOutpostConfiguration1144 implements FeatureConfiguration {
    public final double probability;

    public PillagerOutpostConfiguration1144(double probability) {
        this.probability = probability;
    }

    public static PillagerOutpostConfiguration1144 deserialize(Dynamic<?> data) {
        return new PillagerOutpostConfiguration1144(data.get("probability").asDouble(0.0D));
    }
}
