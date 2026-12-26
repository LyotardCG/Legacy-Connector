package legacyconnector.v1_7_10.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.math.MathHelper;
import legacyconnector.v1_7_10.codechicken.lib.vec.Matrix4;
import legacyconnector.v1_7_10.codechicken.lib.vec.Quat;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rotation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Scale;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;

/** Ready-made models: the icosahedron ChickenBones' mods turn above their blocks. */
public class CCModelLibrary {
    /** As triangles. */
    public static CCModel icosahedron4 = CCModel.newModel(4, 60);
    /** The same as quads whose last two corners are one. */
    public static CCModel icosahedron7 = CCModel.newModel(7, 80);

    /**
     * The twenty faces as corner numbers. The upper and lower five have their tip on a corner's end of the texture (v 0 to 1/4, 1 to 3/4), the ten around the
     * middle point down and up in turn (1/4 to 3/4).
     */
    private static final int[][] FACES = {
        {1, 0, 5}, {1, 5, 9}, {1, 9, 8}, {1, 8, 6}, {1, 6, 0},
        {0, 11, 10}, {5, 10, 4}, {9, 4, 2}, {8, 2, 7}, {6, 7, 11},
        {2, 8, 9}, {7, 6, 8}, {11, 0, 6}, {10, 5, 0}, {4, 9, 5},
        {3, 2, 4}, {3, 7, 2}, {3, 11, 7}, {3, 10, 11}, {3, 4, 10}};
    /** v of the tip and of the base for each group of five faces. */
    private static final double[][] V = {{0, 0.25}, {0.25, 0.75}, {0.75, 0.25}, {1, 0.75}};

    static {
        double p = MathHelper.phi;
        Vector3[] corners = {new Vector3(-1, p, 0), new Vector3(1, p, 0), new Vector3(1, -p, 0), new Vector3(-1, -p, 0),
            new Vector3(0, -1, p), new Vector3(0, 1, p), new Vector3(0, 1, -p), new Vector3(0, -1, -p),
            new Vector3(p, 0, -1), new Vector3(p, 0, 1), new Vector3(-p, 0, 1), new Vector3(-p, 0, -1)};
        // stands on corner 3 with corner 1 at the top
        Quat upright = Quat.aroundAxis(0, 0, 1, Math.atan(1 / p));
        for (Vector3 c : corners) upright.rotate(c);
        for (int f = 0; f < FACES.length; f++) {
            double[] v = V[f / 5];
            Vertex5[] face = {new Vertex5(corners[FACES[f][0]].copy(), 0.5, v[0]), new Vertex5(corners[FACES[f][1]].copy(), 0, v[1]),
                new Vertex5(corners[FACES[f][2]].copy(), 1, v[1])};
            for (int i = 0; i < 3; i++) icosahedron4.verts[f * 3 + i] = face[i].copy();
            for (int i = 0; i < 4; i++) icosahedron7.verts[f * 4 + i] = face[Math.min(i, 2)].copy();
        }
        icosahedron4.computeNormals().smoothNormals();
        icosahedron7.computeNormals().smoothNormals();
    }

    /** The matrix that turns, then scales, then moves to the position. */
    public static Matrix4 getRenderMatrix(Vector3 position, Rotation rotation, double scale) {
        return new Matrix4().translate(position).apply(new Scale(scale)).apply(rotation);
    }
}
