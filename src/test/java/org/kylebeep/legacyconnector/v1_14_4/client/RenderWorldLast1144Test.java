package org.kylebeep.legacyconnector.v1_14_4.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

/** While 1.14.4 handlers draw, the model-view holds the camera's rotation; afterwards it is what it was, also when a handler throws. */
class RenderWorldLast1144Test {
    @Test
    void theModelViewIsTurnedForTheHandlersOnly() {
        Matrix4f before = new Matrix4f(RenderSystem.getModelViewStack());
        Matrix4f camera = new Matrix4f().rotateX(0.5F).rotateY(2.0F);
        Matrix4f[] seen = new Matrix4f[1];
        RenderWorldLast1144.turned(camera, () -> seen[0] = new Matrix4f(RenderSystem.getModelViewStack()));
        assertEquals(camera, seen[0]);
        assertEquals(before, new Matrix4f(RenderSystem.getModelViewStack()));
        assertThrows(IllegalStateException.class, () -> RenderWorldLast1144.turned(camera, () -> { throw new IllegalStateException(); }));
        assertEquals(before, new Matrix4f(RenderSystem.getModelViewStack()));
    }

    /** The depth is copied only for a pack in which a mod listens. */
    @Test
    void aListenerIsNoticed() {
        assertFalse(RenderWorldLast1144.heard());
        java.util.function.Consumer<RenderWorldLast1144> handler = e -> {};
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(RenderWorldLast1144.class, handler);
        try {
            assertTrue(RenderWorldLast1144.heard());
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(handler);
        }
        assertFalse(RenderWorldLast1144.heard());
    }
}
