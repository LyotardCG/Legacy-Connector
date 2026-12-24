package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.neoforged.neoforge.client.GlStateBackup;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Loss row 25 (1.16.5): a pop restores what 1.16.5's push masks saved ({@code GL_ENABLE_BIT} with {@code GL_LIGHTING_BIT} or {@code GL_TEXTURE_BIT}),
 * and leaves what they did not cover as the mod set it. The GL context is a fake: the test checks what is saved and written back.
 */
class GlAttributes1165Test {
    /** Game state as plain fields. */
    static final class FakeGl implements GlAttributes1165.Gl {
        GlStateBackup state = new GlStateBackup();
        boolean stencil;
        boolean fogOff;
        Vector3f[] lights = {new Vector3f(0.2F, 1.0F, -0.7F), new Vector3f(-0.2F, 1.0F, 0.7F)};
        int active;
        int[] bound = new int[GlAttributes1165.UNITS];
        int[] shader = new int[GlAttributes1165.UNITS];

        @Override public GlStateBackup switches() { return copy(state); }
        @Override public void switches(GlStateBackup s) { state = copy(s); }
        @Override public boolean stencilTest() { return stencil; }
        @Override public void stencilTest(boolean on) { stencil = on; }
        @Override public boolean fogOff() { return fogOff; }
        @Override public void fogOff(boolean off) { fogOff = off; }
        @Override public Vector3f[] lights() { return lights; }
        @Override public void lights(Vector3f a, Vector3f b) { lights = new Vector3f[] {a, b}; }
        @Override public int activeUnit() { return active; }
        @Override public void activeUnit(int unit) { active = unit; }
        @Override public int boundTexture(int unit) { return bound[unit]; }
        @Override public void bindTexture(int unit, int texture) { active = unit; bound[unit] = texture; }
        @Override public int shaderTexture(int slot) { return shader[slot]; }
        @Override public void shaderTexture(int slot, int texture) { shader[slot] = texture; }
        float[] color = {1, 1, 1, 1};
        float[] fog = {0, 1, 0, 0, 0, 0};
        int[] viewport = {0, 0, 854, 480};
        int[] scissor = {0, 0, 0, 0};
        int mode = 0x1700;
        @Override public float[] shaderColor() { return color; }
        @Override public void shaderColor(float[] c) { color = c.clone(); }
        @Override public float[] fog() { return fog; }
        @Override public void fog(float[] f) { fog = f.clone(); }
        @Override public int[] viewport() { return viewport; }
        @Override public void viewport(int[] b) { viewport = b.clone(); }
        @Override public int[] scissorBox() { return scissor; }
        @Override public void scissorBox(int[] b) { scissor = b.clone(); }
        @Override public int matrixMode() { return mode; }
        @Override public void matrixMode(int m) { mode = m; }

        private static GlStateBackup copy(GlStateBackup s) {
            GlStateBackup c = new GlStateBackup();
            c.blendEnabled = s.blendEnabled;
            c.blendSrcRgb = s.blendSrcRgb;
            c.blendDestRgb = s.blendDestRgb;
            c.depthFunc = s.depthFunc;
            c.depthEnabled = s.depthEnabled;
            c.depthMask = s.depthMask;
            c.cullEnabled = s.cullEnabled;
            c.polyOffsetFillEnabled = s.polyOffsetFillEnabled;
            c.polyOffsetLineEnabled = s.polyOffsetLineEnabled;
            c.polyOffsetFactor = s.polyOffsetFactor;
            c.colorLogicEnabled = s.colorLogicEnabled;
            c.scissorEnabled = s.scissorEnabled;
            c.colorMaskRed = s.colorMaskRed;
            return c;
        }
    }

    private FakeGl gl;
    private GlAttributes1165.Gl live;

    @BeforeEach
    void fake() {
        live = GlAttributes1165.gl;
        gl = new FakeGl();
        GlAttributes1165.gl = gl;
        GlAttributes1165.clear();
    }

    @AfterEach
    void restore() {
        GlAttributes1165.gl = live;
        GlAttributes1165.clear();
    }

    @Test
    void aRawPushOfEveryGroupRestoresWhatTheCoreProfileStillHas() {
        gl.state.blendEnabled = true;
        gl.state.blendSrcRgb = 0x0302;
        gl.state.blendDestRgb = 0x0303;
        gl.state.depthMask = true;
        gl.state.depthFunc = 0x0203;
        gl.state.scissorEnabled = false;
        gl.color = new float[] {1, 1, 1, 1};
        gl.viewport = new int[] {0, 0, 854, 480};

        RawGl1165.glPushAttrib(0xFFFFF); // GL_ALL_ATTRIB_BITS
        gl.state.blendEnabled = false;
        gl.state.blendSrcRgb = 1;
        gl.state.blendDestRgb = 0;
        gl.state.depthMask = false;
        gl.state.depthFunc = 0x0207;
        gl.state.scissorEnabled = true;
        gl.scissor = new int[] {10, 10, 50, 50};
        gl.color = new float[] {0.5F, 0, 0, 1};
        gl.viewport = new int[] {0, 0, 64, 64};
        gl.mode = 0x1701;
        RawGl1165.glPopAttrib();

        assertTrue(gl.state.blendEnabled);
        assertEquals(0x0302, gl.state.blendSrcRgb);
        assertEquals(0x0303, gl.state.blendDestRgb);
        assertTrue(gl.state.depthMask);
        assertEquals(0x0203, gl.state.depthFunc);
        assertFalse(gl.state.scissorEnabled);
        assertEquals(0, gl.scissor[2], "the scissor box");
        assertEquals(1.0F, gl.color[1], "the current colour");
        assertEquals(854, gl.viewport[2]);
        assertEquals(0x1700, gl.mode, "the matrix mode");
        assertEquals(0, GlAttributes1165.depth());
    }

    @Test
    void aRawScissorPushRestoresTheScissorOnly() {
        gl.state.blendEnabled = true;
        RawGl1165.glPushAttrib(0x80000); // GL_SCISSOR_BIT
        gl.state.scissorEnabled = true;
        gl.scissor = new int[] {1, 2, 3, 4};
        gl.state.blendEnabled = false;
        RawGl1165.glPopAttrib();
        assertFalse(gl.state.scissorEnabled);
        assertEquals(0, gl.scissor[0]);
        assertFalse(gl.state.blendEnabled, "the blend switch is not in GL_SCISSOR_BIT");
    }

    @Test
    void theTextureGroupRestoresSwitchesAndBindingsOnly() {
        gl.state.blendEnabled = true;
        gl.state.depthMask = true;
        gl.bound[0] = 5;
        gl.bound[2] = 9;
        gl.shader[0] = 5;
        gl.active = 2;

        GlState1165.pushTextureAttributes();
        gl.state.blendEnabled = false;
        gl.state.scissorEnabled = true;
        gl.state.polyOffsetFillEnabled = true;
        gl.state.depthMask = false;          // GL_DEPTH_BUFFER_BIT: not in the mask
        gl.state.blendSrcRgb = 0x0302;       // GL_COLOR_BUFFER_BIT: not in the mask
        gl.stencil = true;
        gl.fogOff = true;
        gl.bindTexture(0, 77);
        gl.shader[0] = 77;
        gl.shader[3] = 12;
        gl.active = 0;
        Vector3f[] lightsInside = {new Vector3f(1, 0, 0), new Vector3f(0, 0, 1)};
        gl.lights = lightsInside;
        GlState1165.popAttributes();

        assertTrue(gl.state.blendEnabled);
        assertFalse(gl.state.scissorEnabled);
        assertFalse(gl.state.polyOffsetFillEnabled);
        assertFalse(gl.stencil);
        assertFalse(gl.fogOff, "fog's switch is in GL_ENABLE_BIT");
        assertFalse(gl.state.depthMask, "the depth mask stays as the mod set it");
        assertEquals(0x0302, gl.state.blendSrcRgb, "the blend function stays as the mod set it");
        assertEquals(5, gl.bound[0]);
        assertEquals(9, gl.bound[2]);
        assertEquals(5, gl.shader[0]);
        assertEquals(0, gl.shader[3]);
        assertEquals(2, gl.active, "the active unit comes back last");
        assertEquals(lightsInside[0], gl.lights[0], "the lights are GL_LIGHTING_BIT, not saved by the texture push");
        assertEquals(0, GlAttributes1165.depth());
    }

    @Test
    void theLightingGroupRestoresTheLightsButNotTheTextures() {
        Vector3f first = new Vector3f(gl.lights[0]);
        GlState1165.pushLightingAttributes();
        gl.lights[0].set(9, 9, 9);              // a mod that changes the vector it was given
        gl.lights(new Vector3f(0, -1, 0), new Vector3f(0, 1, 0));
        gl.bindTexture(1, 44);
        gl.state.cullEnabled = true;
        GlState1165.popAttributes();

        assertEquals(first, gl.lights[0], "a copy was saved");
        assertEquals(44, gl.bound[1], "textures are GL_TEXTURE_BIT, not saved by the lighting push");
        assertFalse(gl.state.cullEnabled);
    }

    @Test
    void pushesNestAndAnUnmatchedPopDoesNothing() {
        gl.state.blendEnabled = false;
        GlState1165.pushLightingAttributes();
        gl.state.blendEnabled = true;
        GlState1165.pushTextureAttributes();
        gl.state.blendEnabled = false;
        GlState1165.popAttributes();
        assertTrue(gl.state.blendEnabled);
        GlState1165.popAttributes();
        assertFalse(gl.state.blendEnabled);
        GlState1165.popAttributes();
        assertFalse(gl.state.blendEnabled);

        for (int i = 0; i < GlAttributes1165.MAX_DEPTH + 5; i++) GlState1165.pushTextureAttributes();
        assertEquals(GlAttributes1165.MAX_DEPTH, GlAttributes1165.depth(), "pushes past the stack are dropped, as GL drops them");
    }
}
