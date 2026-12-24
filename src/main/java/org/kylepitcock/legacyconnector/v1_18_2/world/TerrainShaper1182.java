package org.kylepitcock.legacyconnector.v1_18_2.world;

import net.minecraft.world.level.levelgen.NoiseRouterData;

/**
 * 1.18.2's {@code TerrainShaper} (gone in 1.19: its splines became density functions, {@code overworld/offset} and so on). Only vanilla's shapers are
 * known: the overworld's (amplified or not), whose density functions 1.21.1 still registers, and the flat ones of the caves, floating islands, nether
 * and end ({@code TerrainProvider}), whose splines were constants, and a mod's shaper built from constant splines ({@code new TerrainShaper(
 * CubicSpline.constant(..), ..)}, as Twilight Forest's dimensions do). A mod's shaper with varying splines is not supported: those splines read
 * 1.18.2's {@code TerrainShaper.Point}, which has no 1.21.1 counterpart.
 */
public final class TerrainShaper1182 {
    /** Overworld shaper: 1.21.1's overworld density functions. */
    public static final int OVERWORLD = 0;
    /** Constant splines: offset, factor and jaggedness are the given numbers. */
    public static final int CONSTANT = 1;

    private static final TerrainShaper1182 OVERWORLD_NORMAL = new TerrainShaper1182(OVERWORLD, false, 0F, 0F, 0F);
    private static final TerrainShaper1182 OVERWORLD_AMPLIFIED = new TerrainShaper1182(OVERWORLD, true, 0F, 0F, 0F);

    private final int kind;
    private final boolean amplified;
    private final float offset;
    private final float factor;
    private final float jaggedness;

    private TerrainShaper1182(int kind, boolean amplified, float offset, float factor, float jaggedness) {
        this.kind = kind;
        this.amplified = amplified;
        this.offset = offset;
        this.factor = factor;
        this.jaggedness = jaggedness;
    }

    /** {@code new TerrainShaper(offset, factor, jaggedness)}: a shaper of constant splines. */
    public TerrainShaper1182(net.minecraft.util.CubicSpline<?, ?> offset, net.minecraft.util.CubicSpline<?, ?> factor,
            net.minecraft.util.CubicSpline<?, ?> jaggedness) {
        this(CONSTANT, false, constant(offset, "offset"), constant(factor, "factor"), constant(jaggedness, "jaggedness"));
    }

    private static float constant(net.minecraft.util.CubicSpline<?, ?> spline, String which) {
        if (spline instanceof net.minecraft.util.CubicSpline.Constant<?, ?> c) return c.value();
        throw new UnsupportedOperationException("a 1.18.2 TerrainShaper with a varying " + which + " spline is not supported (only constant splines)");
    }

    public int kind() {
        return kind;
    }

    public boolean amplified() {
        return amplified;
    }

    /** The constant offset spline's value (before the global offset of -0.50375 1.18.2 added). */
    public float constantOffset() {
        return offset;
    }

    public float constantFactor() {
        return factor;
    }

    public float constantJaggedness() {
        return jaggedness;
    }

    /** {@code TerrainShaper.overworld(amplified)} and {@code TerrainProvider.overworld(amplified)}. */
    public static TerrainShaper1182 overworld(boolean amplified) {
        return amplified ? OVERWORLD_AMPLIFIED : OVERWORLD_NORMAL;
    }

    /** {@code TerrainProvider.caves()}: all three splines 0. */
    public static TerrainShaper1182 caves() {
        return new TerrainShaper1182(CONSTANT, false, 0F, 0F, 0F);
    }

    /** {@code TerrainProvider.floatingIslands()}: all three splines 0. */
    public static TerrainShaper1182 floatingIslands() {
        return new TerrainShaper1182(CONSTANT, false, 0F, 0F, 0F);
    }

    /** {@code TerrainProvider.nether()}: all three splines 0. */
    public static TerrainShaper1182 nether() {
        return new TerrainShaper1182(CONSTANT, false, 0F, 0F, 0F);
    }

    /** {@code TerrainProvider.end()}: factor 1, offset and jaggedness 0. */
    public static TerrainShaper1182 end() {
        return new TerrainShaper1182(CONSTANT, false, 0F, 1F, 0F);
    }

    /** {@code TerrainShaper.peaksAndValleys(weirdness)}: the same fold 1.21.1 keeps in {@code NoiseRouterData}. */
    public static float peaksAndValleys(float weirdness) {
        return NoiseRouterData.peaksAndValleys(weirdness);
    }
}
