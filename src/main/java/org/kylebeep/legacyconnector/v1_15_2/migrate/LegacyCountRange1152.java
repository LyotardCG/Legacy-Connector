package org.kylebeep.legacyconnector.v1_15_2.migrate;

import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;

/** Minecraft 1.15's {@code CountRangeDecoratorConfiguration} (MCP {@code CountRangeConfig}): {@code count} positions at a height in the range. */
public class LegacyCountRange1152 implements DecoratorConfiguration1171 {
    public final int count;
    public final int bottomOffset;
    public final int topOffset;
    public final int maximum;

    public LegacyCountRange1152(int count, int bottomOffset, int topOffset, int maximum) {
        this.count = count;
        this.bottomOffset = bottomOffset;
        this.topOffset = topOffset;
        this.maximum = maximum;
    }
}
