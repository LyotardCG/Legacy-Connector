package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.pipeline.RenderCall;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.Test;

/** Closing a texture whose set-up still waits in the render queue. */
class PatientDynamicTextureTest {
    @Test
    void aCloseWaitsForTheSetUp() throws Exception {
        assertFalse(RenderSystem.isOnRenderThread());
        var field = RenderSystem.class.getDeclaredField("recordingQueue");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var queue = (ConcurrentLinkedQueue<RenderCall>) field.get(null);
        List<RenderCall> before = new ArrayList<>(queue);
        queue.clear();
        try {
            var texture = new PatientDynamicTexture(new NativeImage(2, 2, true));
            assertEquals(2, queue.size(), "the game's set-up, then ours");
            queue.poll(); // needs a window
            texture.close();
            assertNotNull(texture.getPixels(), "the set-up reads them");
            queue.poll().execute();
            assertNull(texture.getPixels());
            texture.close();
        } finally {
            queue.clear();
            queue.addAll(before);
        }
    }
}
