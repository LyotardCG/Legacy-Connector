package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.vertex.PoseStack;

/**
 * A 1.16 mod's {@code MatrixStack.push()}/{@code pop()}. 1.16 made a new entry on every push and dropped it on pop, so a matrix a mod took with
 * {@code getLast().getMatrix()} kept its value after the pop: Immersive Engineering's buffered draws keep that matrix until they are drawn after the
 * block entities. 1.21.1's {@code pushPose} does the same, but a performance mod may pool the entries (Sodium reuses popped ones), and the next push
 * overwrote the kept matrix: every buffered draw of the frame landed where the last block entity stood. The mod's own pushes and pops make and drop
 * entries as 1.16 did, so what it kept stays its own.
 */
public final class PoseStack1165 {
    private PoseStack1165() {}

    public static void push(PoseStack stack) {
        stack.poseStack.addLast(stack.last().copy());
    }

    public static void pop(PoseStack stack) {
        stack.poseStack.removeLast();
    }
}
