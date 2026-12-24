package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.management.ManagementFactory;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

/** User clip planes cut on the CPU for draws no fixed-function program makes (ClipMesh). Vertices: x, y, z and one attribute (100 x). */
class ClipMeshTest {
    private static float[][] square() {
        float[][] poly = new float[10][4];
        float[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        for (int i = 0; i < 4; i++) poly[i] = new float[] {corners[i][0], corners[i][1], 0, 100 * corners[i][0]};
        return poly;
    }

    private static float area(float[][] poly, int n) {
        float a = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            a += poly[i][0] * poly[j][1] - poly[j][0] * poly[i][1];
        }
        return a / 2;
    }

    @Test
    void oneplaneKeepsTheSideGlKept() {
        float[][] poly = square();
        int n = ClipMesh.clipPolygon(poly, 4, new float[][] {{1, 0, 0, -0.5F}}, 1, new Matrix4f(), new float[10][4]);
        assertEquals(4, n);
        assertEquals(0.5F, area(poly, n), 1e-6F); // counter-clockwise kept: same winding
        for (int i = 0; i < n; i++) {
            assertTrue(poly[i][0] >= 0.5F - 1e-6F);
            assertEquals(100 * poly[i][0], poly[i][3], 1e-4F); // attributes interpolated linearly along the cut edge
        }
    }

    @Test
    void twoPlanesCutACorner() {
        float[][] poly = square();
        int n = ClipMesh.clipPolygon(poly, 4, new float[][] {{1, 0, 0, -0.5F}, {0, 1, 0, -0.5F}}, 2, new Matrix4f(), new float[10][4]);
        assertEquals(4, n);
        assertEquals(0.25F, area(poly, n), 1e-6F);
    }

    @Test
    void aDiagonalPlaneMakesATriangle() {
        float[][] poly = square();
        int n = ClipMesh.clipPolygon(poly, 4, new float[][] {{-1, -1, 0, 0.5F}}, 1, new Matrix4f(), new float[10][4]);
        assertEquals(3, n);
        assertEquals(0.125F, area(poly, n), 1e-6F);
    }

    @Test
    void everythingOutsideLeavesNothing() {
        float[][] poly = square();
        assertEquals(0, ClipMesh.clipPolygon(poly, 4, new float[][] {{1, 0, 0, -2}}, 1, new Matrix4f(), new float[10][4]));
    }

    /** The plane is in eye space: the model-view moves the geometry, not the plane (GL's clipping before the projection). */
    @Test
    void planesAreInEyeSpace() {
        float[][] poly = square();
        Matrix4f modelView = new Matrix4f().translation(1, 0, 0);
        int n = ClipMesh.clipPolygon(poly, 4, new float[][] {{1, 0, 0, -1.5F}}, 1, modelView, new float[10][4]);
        assertEquals(0.5F, area(poly, n), 1e-6F);
        for (int i = 0; i < n; i++) assertTrue(poly[i][0] >= 0.5F - 1e-6F); // object x >= 0.5 is eye x >= 1.5
    }

    @Test
    void segmentsAreCut() {
        float[][] seg = {{0, 0, 0, 0}, {2, 0, 0, 200}};
        assertEquals(2, ClipMesh.clipSegment(seg, new float[][] {{1, 0, 0, -1}}, 1, new Matrix4f()));
        assertArrayEquals(new float[] {1, 0, 0, 100}, seg[0], 1e-5F);
        assertArrayEquals(new float[] {2, 0, 0, 200}, seg[1], 1e-5F);
        float[][] gone = {{0, 0, 0, 0}, {0.5F, 0, 0, 50}};
        assertEquals(0, ClipMesh.clipSegment(gone, new float[][] {{1, 0, 0, -1}}, 1, new Matrix4f()));
    }

    @Test
    void stripsKeepTheirWinding() {
        assertArrayEquals(new int[] {0, 1, 2, 2, 1, 3}, ClipMesh.primitives(VertexFormat.Mode.TRIANGLE_STRIP, 4));
        assertArrayEquals(new int[] {0, 1, 2, 0, 2, 3}, ClipMesh.primitives(VertexFormat.Mode.TRIANGLE_FAN, 4));
        assertArrayEquals(new int[] {0, 1, 1, 2}, ClipMesh.primitives(VertexFormat.Mode.DEBUG_LINE_STRIP, 3));
        assertNull(ClipMesh.primitives(VertexFormat.Mode.LINES, 4));
    }

    /** With no plane on, the draw path does nothing more than ask: no pass over the mesh, no allocation. */
    @Test
    void noPlaneOnAllocatesNothing() {
        ClipMesh.Planes none = out -> 0;
        float[][] out = new float[6][4];
        for (int i = 0; i < 20_000; i++) assertEquals(0, ClipMesh.active(none, out));
        com.sun.management.ThreadMXBean threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long id = Thread.currentThread().getId();
        long before = threads.getThreadAllocatedBytes(id);
        int sum = 0;
        for (int i = 0; i < 100_000; i++) sum += ClipMesh.active(none, out);
        long allocated = threads.getThreadAllocatedBytes(id) - before;
        assertEquals(0, sum);
        assertTrue(allocated < 4096, "allocated " + allocated + " bytes");
        assertEquals(0, ClipMesh.active(null, out));
    }
}
