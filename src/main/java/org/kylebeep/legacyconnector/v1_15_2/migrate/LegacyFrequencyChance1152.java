package org.kylebeep.legacyconnector.v1_15_2.migrate;

import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;

/** Minecraft 1.15's {@code FrequencyChanceDecoratorConfiguration}: tries {@code count} times, each kept with {@code chance}. */
public class LegacyFrequencyChance1152 implements DecoratorConfiguration1171 {
    public final int count;
    public final float chance;

    public LegacyFrequencyChance1152(int count, float chance) {
        this.count = count;
        this.chance = chance;
    }
}
