package org.kylepitcock.legacyconnector.v1_17_1.world;

/** 1.17's {@code FrequencyWithExtraChanceDecoratorConfiguration}: {@code count}, or {@code count + extraCount} with chance {@code extraChance}. */
public class FrequencyWithExtraChanceDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public final int count;
    public final float extraChance;
    public final int extraCount;

    public FrequencyWithExtraChanceDecoratorConfiguration1171(int count, float extraChance, int extraCount) {
        this.count = count;
        this.extraChance = extraChance;
        this.extraCount = extraCount;
    }
}
