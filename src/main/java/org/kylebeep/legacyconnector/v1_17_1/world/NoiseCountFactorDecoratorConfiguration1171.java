package org.kylebeep.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 1.16/1.17's {@code NoiseCountFactorDecoratorConfiguration} ({@code count_noise_biased}): {@code ceil((noise + noiseOffset) * noiseToCountRatio)} times,
 * the noise being the biome info noise at {@code x / noiseFactor, z / noiseFactor}; 1.18 made it {@code NoiseBasedCountPlacement} with the same values.
 */
public class NoiseCountFactorDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public static final Codec<NoiseCountFactorDecoratorConfiguration1171> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("noise_to_count_ratio").forGetter(c -> c.noiseToCountRatio),
            Codec.DOUBLE.fieldOf("noise_factor").forGetter(c -> c.noiseFactor),
            Codec.DOUBLE.optionalFieldOf("noise_offset", 0.0D).forGetter(c -> c.noiseOffset)).apply(i, NoiseCountFactorDecoratorConfiguration1171::new));

    public final int noiseToCountRatio;
    public final double noiseFactor;
    public final double noiseOffset;

    public NoiseCountFactorDecoratorConfiguration1171(int noiseToCountRatio, double noiseFactor, double noiseOffset) {
        this.noiseToCountRatio = noiseToCountRatio;
        this.noiseFactor = noiseFactor;
        this.noiseOffset = noiseOffset;
    }

    /** 1.14's and 1.15's form, with the heightmap to place on (1.16 made that a decorator of its own; {@code LegacyDecorator1152} reads it). */
    public NoiseCountFactorDecoratorConfiguration1171(int noiseToCountRatio, double noiseFactor, double noiseOffset,
            net.minecraft.world.level.levelgen.Heightmap.Types heightmap) {
        this(noiseToCountRatio, noiseFactor, noiseOffset);
        this.heightmap = heightmap;
    }

    /** The heightmap a 1.14 or 1.15 mod named, or null. */
    public net.minecraft.world.level.levelgen.Heightmap.Types heightmap;
}
