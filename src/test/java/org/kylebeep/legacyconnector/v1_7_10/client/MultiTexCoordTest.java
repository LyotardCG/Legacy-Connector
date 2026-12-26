package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL13;
import org.junit.jupiter.api.Test;

/** {@code glBegin} geometry that gives its texture coordinates per unit is drawn with those of unit 0. */
class MultiTexCoordTest {
    @Test
    void unitZeroIsTheTextureCoordinateAndOtherUnitsLeaveItAlone() {
        RenderContext.immediate().begin(LegacyVertices.GL_QUADS);
        try {
            GL13.glMultiTexCoord2d(GL13.GL_TEXTURE0, 0.25, 0.75);
            GL13.glMultiTexCoord2d(GL13.GL_TEXTURE1, 0, 0);
            GL11.glVertex3d(1, 2, 3);
            GL13.glMultiTexCoord2f(GL13.GL_TEXTURE0, 1, 0.5F);
            GL13.glMultiTexCoord2f(GL13.GL_TEXTURE2, 0, 0);
            GL11.glVertex3d(4, 5, 6);
            var vertices = RenderContext.immediate().mcc$vertices();
            assertEquals(2, vertices.size());
            assertArrayEquals(new double[] {0.25, 0.75}, new double[] {vertices.get(0)[3], vertices.get(0)[4]});
            assertArrayEquals(new double[] {1, 0.5}, new double[] {vertices.get(1)[3], vertices.get(1)[4]});
        } finally {
            RenderContext.immediate().cancel();
        }
    }
}
