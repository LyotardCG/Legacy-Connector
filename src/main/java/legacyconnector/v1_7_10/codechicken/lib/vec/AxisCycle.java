package legacyconnector.v1_7_10.codechicken.lib.vec;

/** The three rotations that move every axis on by 0, 1 or 2 places (x to y to z to x). */
public class AxisCycle {
    public static Transformation[] cycles = {new RedundantTransformation(), new AxisTransformation(3, 1, 2), new AxisTransformation(2, 3, 1)};
}
