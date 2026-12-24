package org.kylepitcock.legacyconnector.v1_16_5.world;

/**
 * Forward stage A1: 1.16's {@code NoiseSamplingSettings} (MCP {@code ScalingSettings}), the scales of a noise generator's terrain noises. 1.19
 * dropped the class; a 1.16 mod builds one for its own noise settings ({@link NoiseSettings1165}) and its generator reads it back.
 */
public final class NoiseSamplingSettings1165 {
    private final double xzScale;
    private final double yScale;
    private final double xzFactor;
    private final double yFactor;

    public NoiseSamplingSettings1165(double xzScale, double yScale, double xzFactor, double yFactor) {
        this.xzScale = xzScale;
        this.yScale = yScale;
        this.xzFactor = xzFactor;
        this.yFactor = yFactor;
    }

    public double xzScale() {
        return xzScale;
    }

    public double yScale() {
        return yScale;
    }

    public double xzFactor() {
        return xzFactor;
    }

    public double yFactor() {
        return yFactor;
    }
}
