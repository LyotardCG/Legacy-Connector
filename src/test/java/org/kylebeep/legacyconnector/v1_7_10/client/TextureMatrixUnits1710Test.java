package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.Test;

/** Each texture unit has a texture matrix of its own: the lightmap unit's leaves the coordinates of the main texture alone. */
class TextureMatrixUnits1710Test {
    /** The texture coordinates the corner (1, 1) of a quad is drawn with after {@code setUp}. */
    private static double[] uvAfter(Runnable setUp) {
        RenderContext.Capture capture = RenderContext.beginCapture();
        Tessellator t = Tessellator.mcc$get$instance();
        try {
            setUp.run();
            t.startDrawingQuads();
            t.addVertexWithUV(0, 1, 0, 0, 0);
            t.addVertexWithUV(1, 1, 0, 1, 0);
            t.addVertexWithUV(1, 0, 0, 1, 1);
            t.addVertexWithUV(0, 0, 0, 0, 1);
            t.draw();
            return new double[] {capture.get(0, 2, 3), capture.get(0, 2, 4)};
        } finally {
            GL11.glMatrixMode(5890);
            GL11.glLoadIdentity();
            GL11.glMatrixMode(5888);
            t.mcc$reset();
            RenderContext.endCapture();
        }
    }

    /** The matrix calls of EntityRenderer.enableLightmap, as weather renderers copied them. */
    private static void lightmapMatrix() {
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glMatrixMode(5890); // GL_TEXTURE
        GL11.glLoadIdentity();
        GL11.glScalef(0.00390625F, 0.00390625F, 0.00390625F);
        GL11.glTranslatef(8.0F, 8.0F, 8.0F);
        GL11.glMatrixMode(5888); // GL_MODELVIEW
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

    private static void mainMatrix() {
        GL11.glMatrixMode(5890);
        GL11.glLoadIdentity();
        GL11.glScalef(0.5F, 0.25F, 1.0F);
        GL11.glMatrixMode(5888);
    }

    @Test
    void theLightmapUnitsMatrixLeavesTheMainTextureAlone() {
        assertArrayEquals(new double[] {1, 1}, uvAfter(TextureMatrixUnits1710Test::lightmapMatrix), 1.0E-6);
    }

    @Test
    void theMainUnitsMatrixStaysThroughTheLightmapUnits() {
        assertArrayEquals(new double[] {0.5, 0.25}, uvAfter(TextureMatrixUnits1710Test::mainMatrix), 1.0E-6);
        assertArrayEquals(new double[] {0.5, 0.25}, uvAfter(() -> {
            mainMatrix();
            lightmapMatrix();
        }), 1.0E-6);
    }

    @Test
    void theLightmapUnitsMatrixStackIsNotTheMainOne() {
        assertArrayEquals(new double[] {0.5, 0.25}, uvAfter(() -> {
            GL11.glMatrixMode(5890);
            GL11.glPushMatrix();
            mainMatrix();
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glMatrixMode(5890);
            GL11.glPopMatrix();
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glMatrixMode(5888);
        }), 1.0E-6);
    }
}
