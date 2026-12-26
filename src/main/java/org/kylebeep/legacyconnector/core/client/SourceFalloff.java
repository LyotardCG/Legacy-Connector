package org.kylebeep.legacyconnector.core.client;

/**
 * How loud 1.7.10's and 1.12.2's sound library (paulscode) made a source at a distance, read from the library. It worked out linear attenuation itself
 * ({@code SourceLWJGLOpenAL.calculateGain}), so stereo files faded as well, and left roll-off to OpenAL ({@code AL_ROLLOFF_FACTOR} on the default distance
 * model, inverse distance clamped, reference distance 1), which places and attenuates mono files only.
 */
public final class SourceFalloff {
    /** {@code SoundSystemConfig.ATTENUATION_ROLLOFF} and {@code ATTENUATION_LINEAR}. */
    public static final int ROLLOFF = 1, LINEAR = 2;

    private SourceFalloff() {}

    public static float gain(int model, float distOrRoll, double distance, boolean mono) {
        return switch (model) {
            case LINEAR -> linear(distance, distOrRoll);
            case ROLLOFF -> mono ? rollOff(distance, distOrRoll) : 1.0F;
            default -> 1.0F;
        };
    }

    /** Full at the source, nothing from the fade distance on. */
    public static float linear(double distance, float fade) {
        if (distance <= 0.0D) return 1.0F;
        if (distance >= fade) return 0.0F;
        return Math.max(0.0F, Math.min(1.0F, 1.0F - (float) (distance / fade)));
    }

    /** OpenAL's {@code AL_INVERSE_DISTANCE_CLAMPED} with reference distance 1 and no largest distance. */
    public static float rollOff(double distance, float factor) {
        double below = 1.0D + Math.max(0.0F, factor) * (Math.max(1.0D, distance) - 1.0D);
        return (float) (1.0D / below);
    }
}
