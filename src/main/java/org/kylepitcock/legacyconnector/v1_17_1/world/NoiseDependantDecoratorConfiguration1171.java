package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 1.16/1.17's {@code NoiseDependantDecoratorConfiguration} ({@code count_noise}): {@code belowNoise} times where the biome info noise is below
 * {@code noiseLevel}, {@code aboveNoise} times elsewhere; 1.18 made it {@code NoiseThresholdCountPlacement} with the same three values.
 */
public class NoiseDependantDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public static final Codec<NoiseDependantDecoratorConfiguration1171> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("noise_level").forGetter(c -> c.noiseLevel),
            Codec.INT.fieldOf("below_noise").forGetter(c -> c.belowNoise),
            Codec.INT.fieldOf("above_noise").forGetter(c -> c.aboveNoise)).apply(i, NoiseDependantDecoratorConfiguration1171::new));

    public final double noiseLevel;
    public final int belowNoise;
    public final int aboveNoise;

    public NoiseDependantDecoratorConfiguration1171(double noiseLevel, int belowNoise, int aboveNoise) {
        this.noiseLevel = noiseLevel;
        this.belowNoise = belowNoise;
        this.aboveNoise = aboveNoise;
    }
}
