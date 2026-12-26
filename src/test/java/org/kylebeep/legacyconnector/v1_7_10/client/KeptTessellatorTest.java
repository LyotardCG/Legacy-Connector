package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import org.junit.jupiter.api.Test;

/** A renderer that kept {@code Tessellator.instance} in a field draws into the capture of the thread that calls it. */
class KeptTessellatorTest {
    private static void quad(Tessellator t, int lowerAlpha) {
        t.setColorRGBA_I(0x102030, 255);
        t.addVertexWithUV(0, 1, 0, 0, 0);
        t.addVertexWithUV(1, 1, 0, 1, 0);
        t.setColorRGBA_I(0x102030, lowerAlpha);
        t.addVertexWithUV(1, 0, 0, 1, 1);
        t.addVertexWithUV(0, 0, 0, 0, 1);
    }

    @Test
    void theKeptObjectDrawsIntoTheCallingThreadsCapture() {
        Tessellator kept = Tessellator.instance;
        RenderContext.Capture capture = RenderContext.beginCapture();
        Tessellator own = Tessellator.mcc$get$instance();
        try {
            assertNotSame(kept, own);
            own.startDrawingQuads();
            kept.addTranslation(5, 0, 0);
            quad(kept, 0);
            kept.addTranslation(-5, 0, 0);
            assertFalse(kept.isDrawing, "the render thread's object is untouched");
            own.draw();
            assertEquals(1, capture.size());
            assertEquals(5, capture.get(0, 0, 0));
            assertEquals(0xFF102030L, (long) capture.get(0, 0, 5));
            assertEquals(0x00102030L, (long) capture.get(0, 2, 5), "a corner's own alpha is kept");
        } finally {
            own.mcc$reset();
            own.setTranslation(0, 0, 0);
            RenderContext.endCapture();
        }
    }

    @Test
    void aNewDrawOnTheKeptObjectEndsTheOpenOne() {
        Tessellator kept = Tessellator.instance;
        RenderContext.Capture capture = RenderContext.beginCapture();
        Tessellator own = Tessellator.mcc$get$instance();
        try {
            own.startDrawingQuads();
            quad(kept, 255);
            kept.startDrawingQuads();
            quad(kept, 255);
            assertTrue(own.isDrawing);
            own.draw();
            assertEquals(2, capture.size());
        } finally {
            own.mcc$reset();
            RenderContext.endCapture();
        }
    }

    @Test
    void onAMeshingThreadTheKeptObjectEndsAndStartsTheBatch() throws Exception {
        Tessellator kept = Tessellator.instance;
        java.util.concurrent.atomic.AtomicReference<Throwable> failure = new java.util.concurrent.atomic.AtomicReference<>();
        Thread mesher = new Thread(() -> {
            RenderContext.Capture capture = RenderContext.beginCapture();
            try {
                Tessellator own = Tessellator.mcc$get$instance();
                assertNotSame(kept, own);
                own.startDrawingQuads(); // the layer starts the draw, as 1.7.10's chunk renderer did
                kept.addTranslation(2, 3, 4);
                kept.setColorRGBA_I(0x204060, 128);
                kept.setBrightness(200);
                kept.setNormal(0, 1, 0);
                kept.addVertexWithUV(0, 1, 0, 0, 0);
                kept.addVertexWithUV(0, 1, 1, 0, 1);
                kept.addVertexWithUV(1, 1, 1, 1, 1);
                kept.addVertexWithUV(1, 1, 0, 1, 0);
                assertEquals(32, Tessellator.mcc$get$rawBufferIndex(kept));
                assertEquals(32, Tessellator.mcc$get$rawBufferIndex(own));
                kept.addTranslation(-2, -3, -4);
                // Malisis' next(): ends the batch and starts another
                kept.draw();
                assertFalse(own.isDrawing);
                kept.startDrawingQuads();
                assertTrue(own.isDrawing);
                own.draw();
                assertEquals(1, capture.size());
                assertEquals(2, capture.get(0, 0, 0));
                assertEquals(4, capture.get(0, 0, 1));
                assertEquals(4, capture.get(0, 0, 2));
                assertEquals(0x80204060L, (long) capture.get(0, 0, 5));
                assertEquals(200, capture.get(0, 0, 6));
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                RenderContext.endCapture();
            }
        });
        mesher.start();
        mesher.join();
        if (failure.get() != null) throw new AssertionError(failure.get());
        assertFalse(kept.isDrawing);
    }
}
