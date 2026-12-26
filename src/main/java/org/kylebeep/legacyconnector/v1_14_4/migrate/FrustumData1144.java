package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * 1.14's {@code FrustumData} (MCP {@code ClippingHelper}): the six planes of a view, asked with positions relative to the camera. 1.15 merged it into
 * {@code Frustum}. The arrays are the 1.14 fields, filled from the matrices of the view.
 */
public class FrustumData1144 {
    /** Right, left, bottom, top, far, near: a, b, c, d of each plane, the inside positive. */
    public final float[][] frustumData = new float[6][4];
    public final float[] projectionMatrix = new float[16];
    public final float[] modelViewMatrix = new float[16];
    public final float[] clip = new float[16];

    private final FrustumIntersection planes = new FrustumIntersection();

    public FrustumData1144() {}

    /** Takes the view of {@code projection} times {@code modelView}. */
    final void set(Matrix4f projection, Matrix4f modelView) {
        projection.get(projectionMatrix);
        modelView.get(modelViewMatrix);
        Matrix4f product = new Matrix4f(projection).mul(modelView);
        product.get(clip);
        planes.set(product);
        int[] order = {FrustumIntersection.PLANE_PX, FrustumIntersection.PLANE_NX, FrustumIntersection.PLANE_NY, FrustumIntersection.PLANE_PY,
                FrustumIntersection.PLANE_PZ, FrustumIntersection.PLANE_NZ};
        Vector4f plane = new Vector4f();
        for (int i = 0; i < order.length; i++) {
            product.frustumPlane(order[i], plane);
            frustumData[i][0] = plane.x;
            frustumData[i][1] = plane.y;
            frustumData[i][2] = plane.z;
            frustumData[i][3] = plane.w;
        }
    }

    /** Called before each question; the game's shared instance follows the camera ({@link Frustum1144}). */
    void refresh() {}

    /** The view as today's frustum, at the origin until it is prepared. */
    final Frustum frustum() {
        refresh();
        return new Frustum(new Matrix4f().set(clip), new Matrix4f());
    }

    public boolean pointInFrustum(float x, float y, float z) {
        refresh();
        return planes.testPoint(x, y, z);
    }

    public boolean sphereInFrustum(float x, float y, float z, float radius) {
        refresh();
        return planes.testSphere(x, y, z, radius);
    }

    public boolean cubeFullyInFrustum(double x0, double y0, double z0, double x1, double y1, double z1) {
        refresh();
        return planes.intersectAab((float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1) == FrustumIntersection.INSIDE;
    }

    public boolean cubeInFrustum(double x0, double y0, double z0, double x1, double y1, double z1) {
        refresh();
        return planes.testAab((float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1);
    }

    public boolean isVisible(AABB box) {
        return cubeInFrustum(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }
}
