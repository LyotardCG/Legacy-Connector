package org.kylepitcock.legacyconnector.v1_18_2.world;

import net.minecraft.util.Mth;

/**
 * 1.18.2's {@code NoiseSlider} (gone in 1.19: a slide is a y gradient in the density functions): the density a top or bottom slide pulls toward, over
 * {@code size} cells starting {@code offset} cells from the edge. {@link Noise1182} turns it into the 1.21.1 slide of a router.
 */
public record NoiseSlider1182(double target, int size, int offset) {
    /** As 1.18.2: the density at {@code y} cells from the edge, pulled toward the target below {@code offset + size}. */
    public double applySlide(double density, double y) {
        if (size <= 0) return density;
        double t = (y - offset) / size;
        return Mth.clampedLerp(target, density, t);
    }
}
