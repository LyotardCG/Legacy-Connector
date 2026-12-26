package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import org.kylebeep.legacyconnector.v1_16_5.client.DisplayLists1165;
import org.kylebeep.legacyconnector.v1_16_5.client.Immediate1165;
import org.kylebeep.legacyconnector.v1_16_5.client.RawGl1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165;

/**
 * 1.14 {@code GlStateManager} entry points that 1.15 dropped or renamed past the SRG join (forward/1.14.4/mc-calls.tsv): they go to the fixed-function
 * emulation the 1.16.5 lane already runs for the same GL calls (display lists, immediate mode, the model-view stack).
 */
public final class Gl1144 {
    private Gl1144() {}

    /** {@code pixelTransferf}: scaled pixel uploads; the core profile has no pixel transfer stage. */
    public static void pixelTransfer(int name, float value) {}

    public static void rotated(double angle, double x, double y, double z) {
        RawGl1165.glRotated(angle, x, y, z);
    }

    public static int genLists(int range) {
        return DisplayLists1165.glGenLists(range);
    }

    public static void newList(int list, int mode) {
        DisplayLists1165.glNewList(list, mode);
    }

    public static void endList() {
        DisplayLists1165.glEndList();
    }

    public static void callList(int list) {
        DisplayLists1165.glCallList(list);
    }

    public static void deleteLists(int list, int range) {
        DisplayLists1165.glDeleteLists(list, range);
    }

    public static void deleteList(int list) {
        deleteLists(list, 1);
    }

    public static void begin(int mode) {
        Immediate1165.glBegin(mode);
    }

    public static void end() {
        Immediate1165.glEnd();
    }

    public static void vertex3f(float x, float y, float z) {
        Immediate1165.glVertex3f(x, y, z);
    }

    public static void texCoord2f(float u, float v) {
        Immediate1165.glTexCoord2f(u, v);
    }

    /** {@code cullFace(GL_FRONT/GL_BACK/...)}: the core-profile call (face culling itself stays RenderSystem's enableCull/disableCull). */
    public static void cullFace(int mode) {
        RenderSystem.assertOnRenderThread();
        org.lwjgl.opengl.GL11.glCullFace(mode);
    }

    /** {@code cullFace(CullFace)}: 1.14's enum of the three faces. */
    public static void cullFace(CullFace1144 face) {
        cullFace(face.value);
    }

    /** {@code setProfile(profile)}: the preset states 1.14 switched for a few vanilla renders (Forge 28 mods use the transparent model one). */
    public static void setProfile(Profile1144 profile) {
        switch (profile) {
            case PLAYER_SKIN -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(770, 771, 1, 0);
            }
            case PLAYER_SKIN_FIRST_PERSON -> RenderSystem.enableBlend();
            case TRANSPARENT_MODEL -> {
                Render1165.color4f(1.0F, 1.0F, 1.0F, 0.15F);
                RenderSystem.depthMask(false);
                RenderSystem.enableBlend();
                RenderSystem.blendFunc(770, 771);
                org.kylebeep.legacyconnector.v1_16_5.client.AlphaTest1165.alphaFunc(516, 0.003921569F);
            }
            default -> {}
        }
    }

    /** {@code unsetProfile(profile)}: back to the defaults. */
    public static void unsetProfile(Profile1144 profile) {
        switch (profile) {
            case PLAYER_SKIN, PLAYER_SKIN_FIRST_PERSON -> RenderSystem.disableBlend();
            case TRANSPARENT_MODEL -> {
                Render1165.color4f(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.depthMask(true);
                RenderSystem.disableBlend();
                org.kylebeep.legacyconnector.v1_16_5.client.AlphaTest1165.alphaFunc(516, 0.1F);
            }
            default -> {}
        }
    }

    /** {@code disableLight(i)}: fixed-function lights are not emulated (1.15 dropped them too); nothing to switch off. */
    public static void disableLight(int light) {}

    /**
     * {@code setupSolidRenderingTextureCombine(argb)}: 1.14 tinted the texture by a constant colour through the texture-environment combiner (spawn eggs, item
     * overlays drawn with a solid colour). The emulated current colour does the same multiplication.
     */
    public static void setupSolidRenderingTextureCombine(int argb) {
        Render1165.color4f((argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F, (argb >>> 24) / 255.0F);
    }

    public static void tearDownSolidRenderingTextureCombine() {
        Render1165.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // 1.14's client array pointers into a bound buffer take the offset as an int, 1.15's as a long

    public static void vertexPointer(int size, int type, int stride, int offset) {
        org.kylebeep.legacyconnector.v1_16_5.migrate.GlFixed1165.vertexPointer(size, type, stride, offset);
    }

    public static void colorPointer(int size, int type, int stride, int offset) {
        org.kylebeep.legacyconnector.v1_16_5.migrate.GlFixed1165.colorPointer(size, type, stride, offset);
    }

    public static void texCoordPointer(int size, int type, int stride, int offset) {
        org.kylebeep.legacyconnector.v1_16_5.client.ClientArrays1165.glTexCoordPointer(size, type, stride, (long) offset);
    }

    public static void normalPointer(int type, int stride, int offset) {
        org.kylebeep.legacyconnector.v1_16_5.client.ClientArrays1165.glNormalPointer(type, stride, (long) offset);
    }

    /** {@code GLX.isNextGen()}, {@code isUsingFBOs()}, {@code supportsOpenGL2()}: every graphics card that runs the game. */
    public static boolean yes() {
        return true;
    }
}
