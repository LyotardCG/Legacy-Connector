package legacyconnector.v1_12_2.net.minecraft.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** The uploader uses its vertex arrays again for every draw: a draw must neither see nor change what an earlier one left. */
class WorldVertexBufferUploaderTest {
    @Test
    void drawsDoNotShareVertices() {
        RenderContext.Capture capture = RenderContext.beginCapture();
        try {
            BufferBuilder buffer = new BufferBuilder(4096);
            WorldVertexBufferUploader uploader = new WorldVertexBufferUploader();
            quad(buffer, 5, true);
            uploader.draw(buffer);
            quad(buffer, 9, false);
            uploader.draw(buffer);
            assertEquals(2, capture.size());
            assertEquals(5, capture.get(0, 0, 0));
            assertEquals(6, capture.get(0, 2, 0));
            assertEquals(0.5, capture.get(0, 0, 3));
            assertEquals(0xFF0A141EL, (long) capture.get(0, 0, 5));
            assertTrue(capture.ownColor(0, 0));
            assertEquals(9, capture.get(1, 0, 0));
            assertEquals(10, capture.get(1, 2, 0));
            assertFalse(capture.ownColor(1, 0));
        } finally {
            RenderContext.endCapture();
        }
    }

    private static void quad(BufferBuilder b, double x, boolean coloured) {
        b.begin(7, coloured ? DefaultVertexFormats.POSITION_TEX_COLOR : DefaultVertexFormats.POSITION);
        double[][] at = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        for (double[] c : at) {
            b.pos(x + c[0], c[1], 0);
            if (coloured) b.tex(0.5, 0.25).color(10, 20, 30, 255);
            b.endVertex();
        }
        b.finishDrawing();
    }
}
