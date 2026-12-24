package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** GL 1.x's texture environment per unit as the multi-texture program reads it (legacy_ff_multi.fsh). */
class TexEnv1165Test {
    @AfterEach
    void reset() {
        TexEnv1165.reset();
    }

    private static void env(int unit, int pname, int value) {
        TexEnv1165.set(TexEnv1165.unit(unit), pname, value);
    }

    /** GL's initial state: modulate, the default combine arguments (texture, previous, constant alpha), unit 0 textured, the others not. */
    @Test
    void initialStateModulatesUnitZero() {
        assertArrayEquals(new float[] {0, 1, 1, 1, 0, 12, 6, 1, 2, 14, 6, 1, 0, 0, 0, 0}, TexEnv1165.uniforms(0, true));
        assertEquals(0.0F, TexEnv1165.uniforms(1, true)[3], "unit 1 does not texture until enabled");
        assertEquals(0.0F, TexEnv1165.uniforms(0, false)[3], "a draw without coordinates for the unit passes it through");
    }

    /**
     * Xaero's World Map 1.16.5, the lit map (GuiMap.setupTexture0/1/2): unit 0 COMBINE, rgb SUBTRACT(primary colour, texture alpha), alpha
     * REPLACE(primary alpha); unit 1 COMBINE, rgb ADD(previous, texture alpha), alpha REPLACE(primary alpha); unit 2 MODULATE.
     */
    @Test
    void xaeroLitMapEnvironment() {
        env(0, 8704, 34160);
        env(0, 34161, 34023);
        env(0, 34176, 34167);
        env(0, 34192, 768);
        env(0, 34177, 5890);
        env(0, 34193, 770);
        env(0, 34162, 7681);
        env(0, 34184, 34167);
        env(0, 34200, 770);
        env(1, 8704, 34160);
        env(1, 34161, 260);
        env(1, 34176, 34168);
        env(1, 34192, 768);
        env(1, 34177, 5890);
        env(1, 34193, 770);
        env(1, 34162, 7681);
        env(1, 34184, 34167);
        env(1, 34200, 770);
        env(2, 8704, 8448);
        TexEnv1165.unit(1).enabled = true;
        TexEnv1165.unit(2).enabled = true;
        // unit 0: combine (5), rgb subtract (5), alpha replace (0), textured; rgb args primary colour (2*4+0), texture alpha (0*4+2), constant alpha
        assertArrayEquals(new float[] {5, 5, 0, 1, 8, 2, 6, 1, 10, 14, 6, 1, 0, 0, 0, 0}, TexEnv1165.uniforms(0, true));
        // unit 1: combine, rgb add (2), alpha replace; rgb args previous colour (3*4+0), texture alpha (2); alpha primary alpha (2*4+2)
        assertArrayEquals(new float[] {5, 2, 0, 1, 12, 2, 6, 1, 10, 14, 6, 1, 0, 0, 0, 0}, TexEnv1165.uniforms(1, true));
        assertEquals(0.0F, TexEnv1165.uniforms(2, true)[0], "unit 2 modulates");
        assertEquals(1.0F, TexEnv1165.uniforms(2, true)[3]);
    }

    @Test
    void modesScalesAndConstantColour() {
        env(0, 8704, 0x1E01);
        assertEquals(1.0F, TexEnv1165.uniforms(0, true)[0], "replace");
        env(0, 8704, 0x0BE2);
        assertEquals(3.0F, TexEnv1165.uniforms(0, true)[0], "blend");
        TexEnv1165.set(TexEnv1165.unit(0), 0x8573, 2.0F);
        assertEquals(2.0F, TexEnv1165.uniforms(0, true)[7], "rgb scale");
        TexEnv1165.unit(0).color[1] = 0.5F;
        assertEquals(0.5F, TexEnv1165.uniforms(0, true)[13]);
        assertEquals(4 * 4 + 1, TexEnv1165.argument(0x84C0, 0x0301), "GL_TEXTURE0, one minus colour");
    }

    @Test
    void getAnswersWhatWasSet() {
        TexEnv1165.set(0x2300, 8704, 34160);
        assertEquals(34160, TexEnv1165.get(0x2300, 8704));
        assertEquals(0x1702, TexEnv1165.get(0x2300, 34176), "GL's initial SOURCE0_RGB is GL_TEXTURE");
        assertEquals(0, TexEnv1165.get(0x2301, 8704), "another target");
    }
}
