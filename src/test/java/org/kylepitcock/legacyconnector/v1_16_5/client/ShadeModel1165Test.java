package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** 1.16's shade model (flat after every render type) and GL's flat shading of an immediate-mode batch. */
class ShadeModel1165Test {
    @AfterEach
    void reset() {
        ShadeModel1165.reset();
    }

    /** A batch whose vertex i has position x = i and colour red = i (other channels 0, alpha 1), normal x = i. */
    private static Immediate1165.Batch batch(int mode, int n) {
        float[] v = new float[n * Immediate1165.FLOATS];
        for (int i = 0; i < n; i++) {
            int o = i * Immediate1165.FLOATS;
            v[o] = i;
            v[o + 3] = i;
            v[o + 6] = 1;
            v[o + 9] = i;
        }
        return new Immediate1165.Batch(mode, v, n, false, false, new float[] {1, 1, 1, 1}, true);
    }

    /** For each output vertex: {source vertex (position), colour/normal source}. */
    private static void assertVertices(Immediate1165.Batch b, int mode, int[][] expected) {
        assertEquals(mode, b.mode(), "mode");
        assertEquals(expected.length, b.count(), "vertex count");
        for (int i = 0; i < expected.length; i++) {
            int o = i * Immediate1165.FLOATS;
            assertEquals(expected[i][0], b.vertices()[o], "position of " + i);
            assertEquals(expected[i][1], b.vertices()[o + 3], "colour of " + i);
            assertEquals(expected[i][1], b.vertices()[o + 9], "normal of " + i);
            assertEquals(1, b.vertices()[o + 6], "alpha of " + i);
        }
    }

    @Test
    void startsFlatAndTakesOnlyGlValues() {
        assertTrue(ShadeModel1165.flat(), "1.16 render types left GL flat");
        ShadeModel1165.shadeModel(ShadeModel1165.GL_SMOOTH);
        assertFalse(ShadeModel1165.flat());
        ShadeModel1165.shadeModel(0x1234);
        assertEquals(ShadeModel1165.GL_SMOOTH, ShadeModel1165.get(), "GL_INVALID_ENUM leaves the model");
        ShadeModel1165.reset();
        assertTrue(ShadeModel1165.flat(), "a render state's clear sets flat");
    }

    @Test
    void independentPrimitivesTakeTheirLastVertex() {
        assertVertices(Immediate1165.flat(batch(7, 8)), 7, new int[][] {{0, 3}, {1, 3}, {2, 3}, {3, 3}, {4, 7}, {5, 7}, {6, 7}, {7, 7}});
        assertVertices(Immediate1165.flat(batch(4, 6)), 4, new int[][] {{0, 2}, {1, 2}, {2, 2}, {3, 5}, {4, 5}, {5, 5}});
        assertVertices(Immediate1165.flat(batch(1, 4)), 1, new int[][] {{0, 1}, {1, 1}, {2, 3}, {3, 3}});
    }

    @Test
    void connectedPrimitivesBecomeIndependentOnes() {
        // triangle strip: (0 1 2), (2 1 3) in GL's winding, provoking i + 2
        assertVertices(Immediate1165.flat(batch(5, 4)), 4, new int[][] {{0, 2}, {1, 2}, {2, 2}, {2, 3}, {1, 3}, {3, 3}});
        // fan: (0 1 2), (0 2 3)
        assertVertices(Immediate1165.flat(batch(6, 4)), 4, new int[][] {{0, 2}, {1, 2}, {2, 2}, {0, 3}, {2, 3}, {3, 3}});
        // quad strip: quad i is (2i, 2i+1, 2i+3, 2i+2), provoking 2i + 3
        assertVertices(Immediate1165.flat(batch(8, 6)), 7, new int[][] {{0, 3}, {1, 3}, {3, 3}, {2, 3}, {2, 5}, {3, 5}, {5, 5}, {4, 5}});
        // line loop: segments (0 1), (1 2), (2 0); the closing one takes vertex 0
        assertVertices(Immediate1165.flat(batch(2, 3)), 1, new int[][] {{0, 1}, {1, 1}, {1, 2}, {2, 2}, {2, 0}, {0, 0}});
        // a polygon takes its first vertex
        assertVertices(Immediate1165.flat(batch(9, 4)), 9, new int[][] {{0, 0}, {1, 0}, {2, 0}, {3, 0}});
    }

    @Test
    void pointsAreLeftAlone() {
        Immediate1165.Batch points = batch(0, 3);
        assertSame(points, Immediate1165.flat(points));
    }
}
