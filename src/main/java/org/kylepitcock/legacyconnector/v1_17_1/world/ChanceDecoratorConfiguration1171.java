package org.kylepitcock.legacyconnector.v1_17_1.world;

/** 1.17's {@code ChanceDecoratorConfiguration}: once every {@code chance} times on average. */
public class ChanceDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public final int chance;

    public ChanceDecoratorConfiguration1171(int chance) {
        this.chance = chance;
    }
}
