package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

/** The camera's rotation once in what a mod draws, whether RenderSystem holds it (entities to weather) or nobody does (sky, after the level). */
class LevelPose1201Test {
    private static final Quaternionf CAMERA = new Quaternionf().rotationYXZ(2.1F, -0.4F, 0);
    private static final Matrix4f VIEW = new Matrix4f().rotation(CAMERA.conjugate(new Quaternionf()));

    @Test
    void aBufferDrawnWithAPoseIsTurnedOnlyWhereRenderSystemHoldsTheRotation() {
        Matrix4f pose = new Matrix4f().translation(3, -1, 7).scale(2);
        assertTrue(LevelPose1201.whole(pose, VIEW, CAMERA).equals(new Matrix4f(VIEW).mul(pose), 1.0E-5F));
        assertEquals(new Matrix4f().translation(3, -1, 7).scale(2), pose, "the pose is the mod's");
        assertSame(pose, LevelPose1201.whole(pose, new Matrix4f(), CAMERA), "the sky, after the level");
        assertSame(pose, LevelPose1201.whole(pose, new Matrix4f().translation(0, 0, -11000), CAMERA), "an interface");
    }

    @Test
    void whatAHookGetsAndRenderSystemMakeTheView() {
        for (Matrix4f system : new Matrix4f[] {new Matrix4f(), VIEW}) {
            PoseStack pose = LevelPose1201.pose(VIEW, system);
            assertTrue(new Matrix4f(system).mul(pose.last().pose()).equals(VIEW, 1.0E-4F));
            assertSame(VIEW, LevelPose1201.withPose(VIEW, pose.last().pose(), system), "an unchanged pose gives the game its own matrix");
            pose.scale(1, -1, 1);
            Matrix4f changed = LevelPose1201.withPose(VIEW, pose.last().pose(), system);
            assertNotSame(VIEW, changed);
            assertTrue(changed.equals(new Matrix4f(VIEW).scale(1, -1, 1), 1.0E-4F));
        }
    }

    @Test
    void aModelViewThatCannotBeTurnedBackIsLeftOut() {
        assertTrue(LevelPose1201.pose(VIEW, new Matrix4f().scale(0)).last().pose().equals(VIEW, 1.0E-6F));
    }

    @Test
    void aHookCannotMutateTheHostViewOrTheRenderSystemMatrix() {
        Matrix4f full = new Matrix4f(VIEW).translate(3, -1, 7);
        Matrix4f system = new Matrix4f(VIEW);
        Matrix4f originalFull = new Matrix4f(full);
        PoseStack pose = LevelPose1201.pose(full, system);
        pose.translate(2, 0, -1);
        assertEquals(originalFull, full);
        assertEquals(VIEW, system);
        assertTrue(LevelPose1201.withPose(full, pose.last().pose(), system)
                .equals(new Matrix4f(originalFull).translate(2, 0, -1), 1.0E-4F));
    }
}
