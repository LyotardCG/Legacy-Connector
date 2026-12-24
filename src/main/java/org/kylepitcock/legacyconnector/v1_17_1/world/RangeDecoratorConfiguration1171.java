package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;

/** 1.17's {@code RangeDecoratorConfiguration}: a height provider (1.18's height range placement). */
public class RangeDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public final HeightProvider height;

    /** 1.17's form: a height provider. */
    private static final com.mojang.serialization.MapCodec<RangeDecoratorConfiguration1171> HEIGHT = HeightProvider.CODEC.fieldOf("height")
            .xmap(RangeDecoratorConfiguration1171::new, c -> c.height);

    /** 1.16's form ({@code TopSolidRangeConfig.CODEC}, which 1.16 mods' decorators read their configuration with): the three numbers. */
    private static final com.mojang.serialization.MapCodec<RangeDecoratorConfiguration1171> NUMBERS =
            com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(i -> i.group(
                    com.mojang.serialization.Codec.INT.optionalFieldOf("bottom_offset", 0).forGetter(c -> c.bottomOffset),
                    com.mojang.serialization.Codec.INT.optionalFieldOf("top_offset", 0).forGetter(c -> c.topOffset),
                    com.mojang.serialization.Codec.INT.optionalFieldOf("maximum", 0).forGetter(c -> c.maximum))
                    .apply(i, RangeDecoratorConfiguration1171::new));

    /**
     * The codec mods build their decorators with: 1.17's {@code height}, or 1.16's numbers (a 1.16 mod's own decorator in its data, whose code reads
     * {@link #bottomOffset} and the others); each configuration is written in the form it was made in.
     */
    public static final com.mojang.serialization.Codec<RangeDecoratorConfiguration1171> CODEC = com.mojang.serialization.Codec
            .mapEither(HEIGHT, NUMBERS)
            .xmap(e -> e.map(c -> c, c -> c), c -> c.bottomOffset < 0 && c.topOffset < 0 && c.maximum < 0
                    ? com.mojang.datafixers.util.Either.<RangeDecoratorConfiguration1171, RangeDecoratorConfiguration1171>left(c)
                    : com.mojang.datafixers.util.Either.<RangeDecoratorConfiguration1171, RangeDecoratorConfiguration1171>right(c))
            .codec();


    /** 1.16's numbers ({@code TopSolidRangeConfig}), for its biased ranges; -1 when the configuration was made from a height provider. */
    public final int bottomOffset, topOffset, maximum;

    public RangeDecoratorConfiguration1171(HeightProvider height) {
        this(height, -1, -1, -1);
    }

    private RangeDecoratorConfiguration1171(HeightProvider height, int bottomOffset, int topOffset, int maximum) {
        this.height = height;
        this.bottomOffset = bottomOffset;
        this.topOffset = topOffset;
        this.maximum = maximum;
    }

    /**
     * 1.16's {@code RangeDecoratorConfiguration(bottomOffset, topOffset, maximum)} ({@code TopSolidRangeConfig}): {@code y = nextInt(maximum - topOffset) +
     * bottomOffset}, an even spread over absolute heights (1.16's world started at 0; the heights stay where 1.16 put them).
     */
    public RangeDecoratorConfiguration1171(int bottomOffset, int topOffset, int maximum) {
        this(net.minecraft.world.level.levelgen.heightproviders.UniformHeight.of(net.minecraft.world.level.levelgen.VerticalAnchor.absolute(bottomOffset),
                net.minecraft.world.level.levelgen.VerticalAnchor.absolute(bottomOffset + Math.max(0, maximum - topOffset - 1))), bottomOffset, topOffset, maximum);
    }
}
