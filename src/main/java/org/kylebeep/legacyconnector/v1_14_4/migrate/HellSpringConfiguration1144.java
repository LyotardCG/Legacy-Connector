package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Stands in for 1.14's {@code HellSpringConfiguration}: nether lava enclosed by netherrack, or open to one side ({@link Plants1144}). */
public class HellSpringConfiguration1144 implements FeatureConfiguration {
    public final boolean insideRock;

    public HellSpringConfiguration1144(boolean insideRock) {
        this.insideRock = insideRock;
    }

    public static HellSpringConfiguration1144 deserialize(Dynamic<?> data) {
        return new HellSpringConfiguration1144(data.get("inside_rock").asBoolean(false));
    }
}
