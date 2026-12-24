package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Forge 1.18.2's handleCameraTransforms: the model's pushes land on a fresh stack, only the transform reaches the real one. */
class LegacyPerspectiveTest {
    @Test
    void aPushingPerspectiveLeavesTheRealStackBalancedWithTheTransformApplied() {
        PoseStack pose = new PoseStack();
        PoseStack.Pose top = pose.last();
        LegacyPerspective.apply(pose, false, fresh -> {
            fresh.pushPose();          // Transformation.push, never popped
            fresh.translate(1, 2, 3);
            return null;
        });
        assertSame(top, pose.last(), "no entry left on the real stack");
        Vector3f t = pose.last().pose().getTranslation(new Vector3f());
        assertEquals(1, t.x, 1e-6);
        assertEquals(2, t.y, 1e-6);
        assertEquals(3, t.z, 1e-6);
    }

    @Test
    void theLeftHandIsFlipped() {
        PoseStack pose = new PoseStack();
        LegacyPerspective.apply(pose, true, fresh -> {
            fresh.pushPose();
            fresh.translate(1, 0, 0);
            return null;
        });
        assertEquals(-1, pose.last().pose().getTranslation(new Vector3f()).x, 1e-6);
    }
}
