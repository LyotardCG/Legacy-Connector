package legacyconnector.v1_7_10.codechicken.lib.vec;

/**
 * A transformation that only swaps and negates axes (quarter turns, axis cycles), so it is exact where a rotation by an angle rounds. Each row names the
 * source axis of a result coordinate: 1, 2, 3 for x, y, z, negative for the negated one.
 */
final class AxisTransformation extends VariableTransformation {
    private final int x;
    private final int y;
    private final int z;

    AxisTransformation(int x, int y, int z) {
        super(matrix(x, y, z));
        this.x = x;
        this.y = y;
        this.z = z;
    }

    private static Matrix4 matrix(int x, int y, int z) {
        double[] m = new double[9];
        int[] rows = {x, y, z};
        for (int r = 0; r < 3; r++) m[r * 3 + Math.abs(rows[r]) - 1] = Integer.signum(rows[r]);
        return new Matrix4(m[0], m[1], m[2], 0, m[3], m[4], m[5], 0, m[6], m[7], m[8], 0, 0, 0, 0, 1);
    }

    private static double pick(int axis, double vx, double vy, double vz) {
        double v = switch (Math.abs(axis)) {
            case 1 -> vx;
            case 2 -> vy;
            default -> vz;
        };
        return axis < 0 ? -v : v;
    }

    @Override
    public void apply(Vector3 v) {
        v.set(pick(x, v.x, v.y, v.z), pick(y, v.x, v.y, v.z), pick(z, v.x, v.y, v.z));
    }

    @Override
    public Transformation inverse() {
        int[] rows = {x, y, z};
        int[] back = new int[3];
        for (int r = 0; r < 3; r++) back[Math.abs(rows[r]) - 1] = Integer.signum(rows[r]) * (r + 1);
        return new AxisTransformation(back[0], back[1], back[2]);
    }

    @Override
    public String toString() {
        return "AxisTransformation(" + x + ", " + y + ", " + z + ")";
    }
}
