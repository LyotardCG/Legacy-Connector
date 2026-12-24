package org.kylepitcock.legacyconnector.v1_16_5.world;

/**
 * Forward stage A1: 1.16's {@code SurfaceNoise} (MCP {@code INoiseGenerator}), the surface noise of a chunk generator. 1.18 dropped the interface; the
 * two game noises that implemented it still exist. A mod keeps them in fields of this type (the verifier takes any object for an interface type) and
 * asks {@code getSurfaceNoiseValue}: the call goes to {@link SurfaceNoises1165#value}. A mod's own implementation implements this interface.
 */
public interface SurfaceNoise1165 {
    double getSurfaceNoiseValue(double x, double y, double yScale, double yMax);
}
