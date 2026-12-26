package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

/** Which second passes of entity renderers are run at the end of the entities ({@link SecondPasses}). */
class SecondPassesTest {
    private static final Matrix4f VIEW = new Matrix4f().rotateY(0.5F);
    private static final SecondPasses.Pass PASS = (pose, buffers) -> {};

    private final SecondPasses.Collector collector = new SecondPasses.Collector();

    @Test
    void anEntityDrawnTwiceHasOnePassTheLastOne() {
        SecondPasses.Pass last = (pose, buffers) -> {};
        Object boat = new Object();
        collector.start();
        collector.add(boat, new PoseStack(), VIEW, PASS);
        collector.add(new Object(), new PoseStack(), VIEW, PASS);
        collector.add(boat, new PoseStack(), VIEW, last);
        List<SecondPasses.Kept> passes = collector.finish(VIEW);
        assertEquals(2, passes.size());
        assertSame(last, passes.get(0).pass());
    }

    @Test
    void nothingIsKeptOutsideTheDrawingOfALevel() {
        collector.add(new Object(), new PoseStack(), VIEW, PASS);   // a screen before the first frame
        collector.start();
        assertTrue(collector.finish(VIEW).isEmpty());
        collector.add(new Object(), new PoseStack(), VIEW, PASS);   // the inventory, or Iris' shadow map of the next frame
        collector.start();
        assertTrue(collector.finish(VIEW).isEmpty());
    }

    @Test
    void aPassOfAnotherViewIsDropped() {
        collector.start();
        collector.add(new Object(), new PoseStack(), new Matrix4f().rotateY(1.5F), PASS);
        collector.add(new Object(), new PoseStack(), new Matrix4f(VIEW), PASS);
        assertEquals(1, collector.finish(VIEW).size());
    }

    @Test
    void aFrameDoesNotSeeThePassesOfTheOneBefore() {
        collector.start();
        collector.add(new Object(), new PoseStack(), VIEW, PASS);
        assertEquals(1, collector.finish(VIEW).size());
        collector.start();
        assertTrue(collector.finish(VIEW).isEmpty());
        collector.start();
        collector.add(new Object(), new PoseStack(), VIEW, PASS);
        collector.start();   // the frame before never came to its end
        assertTrue(collector.finish(VIEW).isEmpty());
    }

    @Test
    void thePoseAndViewAreCopies() {
        PoseStack pose = new PoseStack();
        pose.translate(1.0F, 2.0F, 3.0F);
        Matrix4f view = new Matrix4f(VIEW);
        collector.start();
        collector.add(new Object(), pose, view, PASS);
        pose.translate(5.0F, 0.0F, 0.0F);
        view.identity();
        List<SecondPasses.Kept> passes = collector.finish(VIEW);
        assertEquals(1, passes.size());
        assertEquals(1.0F, passes.get(0).pose().last().pose().m30());
    }
}
