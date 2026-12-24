package org.kylepitcock.legacyconnector.v1_17_1.world;

/** 1.17's {@code ChanceDecoratorConfiguration}: once every {@code chance} times on average. */
public class ChanceDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public final int chance;

    /**
     * The codec mods build their decorators with. 1.17 limited the chance to 0..256; 1.16's {@code ChanceConfig}, which this class also stands for, took
     * any int (a 1.16 mod's own placement may use a chance far above 256, read by its own code), so the 1.16 codec is kept: 1.17 values still fit.
     */
    public static final com.mojang.serialization.Codec<ChanceDecoratorConfiguration1171> CODEC = com.mojang.serialization.Codec.INT
            .fieldOf("chance").xmap(ChanceDecoratorConfiguration1171::new, c -> c.chance).codec();


    public ChanceDecoratorConfiguration1171(int chance) {
        this.chance = chance;
    }
}
