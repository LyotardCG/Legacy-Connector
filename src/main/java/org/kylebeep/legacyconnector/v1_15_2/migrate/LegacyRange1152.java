package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Dynamic;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;

/**
 * Minecraft 1.13 to 1.15's {@code RangeDecoratorConfiguration} (MCP {@code TopSolidRangeConfig}): {@code min} to {@code max - 1} tries. 1.16 gave the name to
 * the height range (three numbers).
 */
public class LegacyRange1152 implements DecoratorConfiguration1171 {
    public final int min;
    public final int max;

    public LegacyRange1152(int min, int max) {
        this.min = min;
        this.max = max;
    }

    /** 1.14/1.15's {@code deserialize(dynamic)}. */
    public static LegacyRange1152 deserialize(Dynamic<?> dynamic) {
        return new LegacyRange1152(dynamic.get("min").asInt(0), dynamic.get("max").asInt(0));
    }
}
