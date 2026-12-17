package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;

/** 1.17's {@code RangeDecoratorConfiguration}: a height provider (1.18's height range placement). */
public class RangeDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public final HeightProvider height;

    public RangeDecoratorConfiguration1171(HeightProvider height) {
        this.height = height;
    }

    /**
     * 1.16's {@code RangeDecoratorConfiguration(bottomOffset, topOffset, maximum)} ({@code TopSolidRangeConfig}): {@code y = nextInt(maximum - topOffset) +
     * bottomOffset}, an even spread over absolute heights (1.16's world started at 0; the heights stay where 1.16 put them).
     */
    public RangeDecoratorConfiguration1171(int bottomOffset, int topOffset, int maximum) {
        this(net.minecraft.world.level.levelgen.heightproviders.UniformHeight.of(net.minecraft.world.level.levelgen.VerticalAnchor.absolute(bottomOffset),
                net.minecraft.world.level.levelgen.VerticalAnchor.absolute(bottomOffset + Math.max(0, maximum - topOffset - 1))));
    }
}
