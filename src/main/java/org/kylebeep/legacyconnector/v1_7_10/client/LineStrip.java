package org.kylebeep.legacyconnector.v1_7_10.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * A textured line in the world. The line pipeline knows a colour only, while GL drew a line like any other primitive, with the bound texture
 * along it; so such a line becomes the rectangle GL rasterised for it: facing the camera, {@code glLineWidth} window pixels wide at each end.
 */
final class LineStrip {
    /** Nearer to the eye than this a line is cut off, as the near plane did (0.05 in the old game). */
    private static final float NEAR = 0.05F;

    private final Matrix4f modelView, projection, inverse;
    private final float width;
    private final int windowWidth, windowHeight;

    /** {@code width}: pixels, 0 where the mod set none (GL began with 1). */
    LineStrip(Matrix4f modelView, Matrix4f projection, float width, int windowWidth, int windowHeight) {
        this.modelView = modelView;
        this.projection = projection;
        this.inverse = modelView.invert(new Matrix4f());
        this.width = width <= 0.0F ? 1.0F : width;
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
    }

    /** The camera of the running draw, or null where a line is not drawn into the world as it is (a chunk being built, a screen). */
    static LineStrip current(RenderContext.State st) {
        if (st.capture != null || !st.texture2d || RenderContext.gui(st) != null) return null;
        Matrix4f modelView = new Matrix4f(), projection = new Matrix4f();
        if (!RenderContext.legacyViewMatrices(modelView, projection) || Math.abs(modelView.determinant()) < 1.0E-20F) return null;
        var game = net.minecraft.client.Minecraft.getInstance();
        var window = game == null ? null : game.getWindow(); // (no game in a unit test)
        return new LineStrip(modelView, projection, st.lineWidth, window == null ? 854 : Math.max(1, window.getWidth()),
                window == null ? 480 : Math.max(1, window.getHeight()));
    }

    /** Whether the texture runs along this line; one coordinate for both ends is a colour only (mostly a mod that gave none). */
    static boolean textured(double[] a, double[] b) {
        return a[3] != b[3] || a[4] != b[4];
    }

    /** The four corners (a's two, then b's two, going round), or null for a line that cannot be seen. */
    double[][] corners(double[] a, double[] b) {
        Vector4f ea = eye(a), eb = eye(b);
        float wa = w(ea), wb = w(eb);
        if (wa < NEAR && wb < NEAR || projection.m00() == 0.0F || projection.m11() == 0.0F) return null;
        if (wa < NEAR) {
            a = between(a, b, (NEAR - wa) / (wb - wa));
            ea = eye(a);
            wa = NEAR;
        } else if (wb < NEAR) {
            b = between(b, a, (NEAR - wb) / (wa - wb));
            eb = eye(b);
            wb = NEAR;
        }
        Vector4f ca = projection.transform(new Vector4f(ea)), cb = projection.transform(new Vector4f(eb));
        // the direction in window pixels; the strip is widened across it
        float dx = (cb.x / wb - ca.x / wa) * windowWidth, dy = (cb.y / wb - ca.y / wa) * windowHeight;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0E-6F) return null; // seen end on
        float px = -dy / length * width, py = dx / length * width;
        Vector3f sa = side(px, py, wa), sb = side(px, py, wb);
        return new double[][] {moved(a, sa, 1), moved(a, sa, -1), moved(b, sb, -1), moved(b, sb, 1)};
    }

    private Vector4f eye(double[] v) {
        return modelView.transform(new Vector4f((float) v[0], (float) v[1], (float) v[2], 1.0F));
    }

    private float w(Vector4f eye) {
        return projection.m03() * eye.x + projection.m13() * eye.y + projection.m23() * eye.z + projection.m33() * eye.w;
    }

    /** Half the width in model units at depth {@code w}: a window pixel spans 2w / (P00 * width) of the eye's space across. */
    private Vector3f side(float px, float py, float w) {
        return inverse.transformDirection(new Vector3f(px * w / (projection.m00() * windowWidth), py * w / (projection.m11() * windowHeight), 0.0F));
    }

    private static double[] moved(double[] v, Vector3f by, int sign) {
        double[] c = v.clone();
        c[0] += sign * by.x;
        c[1] += sign * by.y;
        c[2] += sign * by.z;
        return c;
    }

    /** The vertex a part {@code t} of the way from {@code a} to {@code b}, with a's colour and light. */
    private static double[] between(double[] a, double[] b, float t) {
        double[] c = a.clone();
        for (int i = 0; i < 5; i++) c[i] = a[i] + (b[i] - a[i]) * t;
        return c;
    }
}
