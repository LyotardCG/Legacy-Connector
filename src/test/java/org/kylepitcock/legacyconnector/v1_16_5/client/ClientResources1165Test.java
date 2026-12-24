package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.resources.metadata.animation.AnimationFrame;
import org.junit.jupiter.api.Test;

/** The 1.16.5 client resource members {@link ClientResources1165} answers, on the 1.21.1 classes. */
class ClientResources1165Test {
    @Test
    void frameTimeIsTheFramesOwnOrMinusOne() {
        assertEquals(7, ClientResources1165.frameTime(new AnimationFrame(2, 7)));
        assertFalse(ClientResources1165.frameTimeUnknown(new AnimationFrame(2, 7)));
        assertEquals(-1, ClientResources1165.frameTime(new AnimationFrame(2)));
        assertTrue(ClientResources1165.frameTimeUnknown(new AnimationFrame(2)));
    }
}
