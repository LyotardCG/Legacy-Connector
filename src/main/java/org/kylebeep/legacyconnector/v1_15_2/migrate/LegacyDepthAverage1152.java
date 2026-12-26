package org.kylebeep.legacyconnector.v1_15_2.migrate;

import org.kylebeep.legacyconnector.v1_16_5.migrate.DepthAverageConfiguration1165;

/** Minecraft 1.13 to 1.15's {@code DepthAverageConfigation} (sic): {@code count} positions around the baseline (1.16 took the count out of it). */
public class LegacyDepthAverage1152 extends DepthAverageConfiguration1165 {
    public final int count;

    public LegacyDepthAverage1152(int count, int baseline, int spread) {
        super(baseline, spread);
        this.count = count;
    }

    /** 1.14/1.15's {@code deserialize(dynamic)}. */
    public static LegacyDepthAverage1152 deserialize(com.mojang.serialization.Dynamic<?> dynamic) {
        return new LegacyDepthAverage1152(dynamic.get("count").asInt(0), dynamic.get("baseline").asInt(0), dynamic.get("spread").asInt(0));
    }
}
