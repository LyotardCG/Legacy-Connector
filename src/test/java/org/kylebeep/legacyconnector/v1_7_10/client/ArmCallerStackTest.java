package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;

/** A first person arm hook that pops once reaches the camera's matrix; the arm's own stack is left as it was. */
class ArmCallerStackTest {
    @Test
    void theMatrixBelowTheArms() {
        PoseStack arm = new PoseStack();
        arm.translate(1, 0, 0);
        arm.pushPose();
        arm.translate(0, 5, 0);
        PoseStack below = CoremodClientSites.callerStack(arm);
        assertEquals(1, below.last().pose().m30());
        assertEquals(0, below.last().pose().m31());
        assertEquals(5, arm.last().pose().m31());
        arm.popPose();
        assertEquals(0, arm.last().pose().m31());
    }

    @Test
    void anArmThatWasNotPushedKeepsItsMatrix() {
        PoseStack arm = new PoseStack();
        arm.translate(2, 0, 0);
        assertEquals(2, CoremodClientSites.callerStack(arm).last().pose().m30());
        assertEquals(2, arm.last().pose().m30());
    }
}
