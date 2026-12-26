package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.FloatBuffer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.EntityRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.OpenGlHelper;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.12.2's {@code enableLightmap} leaves a white colour and the game's lightmap on its unit, as the 1.12.2 method did. */
class LightmapSwitch1122Test {
    /** Without the constructor, which reads the game. */
    @SuppressWarnings("removal")
    private static EntityRenderer renderer() throws ReflectiveOperationException {
        var uf = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        uf.setAccessible(true);
        return (EntityRenderer) ((sun.misc.Unsafe) uf.get(null)).allocateInstance(EntityRenderer.class);
    }

    @Test
    void switchingItOnLeavesAWhiteColour() throws ReflectiveOperationException {
        EntityRenderer renderer = renderer();
        try {
            GlStateManager.color(0.25F, 0.5F, 0.75F, 0.5F);
            renderer.enableLightmap();
            FloatBuffer colour = FloatBuffer.allocate(4);
            RenderContext.currentColor(colour);
            assertArrayEquals(new float[] {1, 1, 1, 1}, colour.array());
            assertArrayEquals(new float[] {1, 1, 1, 1}, GlStateManager.mcc$color());
            assertEquals(0, RenderContext.activeUnit());
            assertTrue(RenderContext.texture2dEnabled());
        } finally {
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            RenderContext.resetState();
        }
    }

    /** The switch itself, on the render thread (glEnable/glDisable do nothing elsewhere). */
    @Test
    void theSwitchesReachTheLightmap() throws ReflectiveOperationException {
        var thread = com.mojang.blaze3d.systems.RenderSystem.class.getDeclaredField("renderThread");
        thread.setAccessible(true);
        Object before = thread.get(null);
        EntityRenderer renderer = renderer();
        thread.set(null, Thread.currentThread());
        try {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 16.0F, 32.0F);
            assertEquals(16 | 32 << 16, RenderContext.vertexLight());
            renderer.disableLightmap();
            assertEquals(0xF000F0, RenderContext.vertexLight(), "off: full bright");
            assertTrue(RenderContext.texture2dEnabled(), "the main texture stays on");
            renderer.enableLightmap();
            assertEquals(16 | 32 << 16, RenderContext.vertexLight(), "on: its light again");
        } finally {
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            RenderContext.resetState();
            thread.set(null, before);
        }
    }
}
