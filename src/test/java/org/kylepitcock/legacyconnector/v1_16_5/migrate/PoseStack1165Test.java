package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** A matrix a 1.16 mod keeps past its pop keeps its value (PoseStack1165), whatever reuses entries later. */
class PoseStack1165Test {
    @Test
    void aKeptMatrixOutlivesThePopAndTheNextPush() {
        PoseStack stack = new PoseStack();
        PoseStack1165.push(stack);
        stack.translate(1.0F, 2.0F, 3.0F);
        Matrix4f kept = stack.last().pose();
        PoseStack1165.pop(stack);

        PoseStack1165.push(stack);
        stack.translate(-5.0F, 0.0F, 0.0F);
        assertNotSame(kept, stack.last().pose(), "a new entry per push");
        PoseStack1165.pop(stack);

        Vector3f t = kept.getTranslation(new Vector3f());
        assertEquals(1.0F, t.x);
        assertEquals(3.0F, t.z);
        assertEquals(1, stack.poseStack.size(), "balanced");
    }
}
