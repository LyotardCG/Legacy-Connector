package org.kylebeep.legacyconnector.v1_15_2.migrate;

import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;

/** Minecraft 1.15's {@code ChanceRangeDecoratorConfiguration}: one position at a height in the range, kept with {@code chance}. */
public class LegacyChanceRange1152 implements DecoratorConfiguration1171 {
    public final float chance;
    public final int bottomOffset;
    public final int topOffset;
    public final int top;

    public LegacyChanceRange1152(float chance, int bottomOffset, int topOffset, int top) {
        this.chance = chance;
        this.bottomOffset = bottomOffset;
        this.topOffset = topOffset;
        this.top = top;
    }
}
