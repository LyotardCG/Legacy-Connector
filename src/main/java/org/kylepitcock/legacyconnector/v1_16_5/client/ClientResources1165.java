package org.kylepitcock.legacyconnector.v1_16_5.client;

import net.minecraft.client.resources.metadata.animation.AnimationFrame;

/**
 * Client resource API of Minecraft 1.16.5 that 1.17 changed ({@code forward/1.16.5/mc-calls.tsv}, forward stage A1). Each helper does what the 1.16.5
 * member did, on the 1.21.1 classes. The API 1.16 shared with later versions has its helpers at the stage of the last version that had it.
 */
public final class ClientResources1165 {
    private ClientResources1165() {}

    // ------------------------------------------------------------------ texture animation frames (1.17 reshaped them)

    /** {@code AnimationFrame.getTime()}: the frame's own time, {@code -1} when the frame names none (1.21.1: {@code getTime(default)}). */
    public static int frameTime(AnimationFrame frame) {
        return frame.getTime(AnimationFrame.UNKNOWN_FRAME_TIME);
    }

    /** {@code AnimationFrame.isTimeUnknown()}: the frame names no time of its own. */
    public static boolean frameTimeUnknown(AnimationFrame frame) {
        return frame.getTime(AnimationFrame.UNKNOWN_FRAME_TIME) == AnimationFrame.UNKNOWN_FRAME_TIME;
    }
}
