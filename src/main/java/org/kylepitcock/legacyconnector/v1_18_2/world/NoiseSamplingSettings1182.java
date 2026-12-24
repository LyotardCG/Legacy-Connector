package org.kylepitcock.legacyconnector.v1_18_2.world;

/**
 * 1.18.2's {@code NoiseSamplingSettings} (gone in 1.19): the scales and factors of the 3D blended noise, per noise cell. {@link Noise1182} turns them into
 * the 1.21.1 {@code BlendedNoise} (scales per block: divided by the cell size; the smear is the cell height).
 */
public record NoiseSamplingSettings1182(double xzScale, double yScale, double xzFactor, double yFactor) {
}
