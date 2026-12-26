package org.kylebeep.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.glsl.FixedFunctionPrograms;

/**
 * The 1.16 alpha test of draws outside any render type: off in a block entity's or entity's renderer (a render type's clear left it off),
 * {@code GL_GREATER 0.1} elsewhere, the mod's own calls on top; and the rule shared with the 1.7.10 and 1.12.2 shims for when the core
 * shader's own discard stands for it.
 */
class AlphaTest1165Test {
    private static final int GL_GEQUAL = 518, GL_NOTEQUAL = 517, GL_LESS = 513;

    @AfterEach
    void back() {
        AlphaTest1165.reset();
    }

    @Test
    void renderersDrawWithoutTheTestAndTheStateAroundThemComesBack() {
        AlphaTest1165.reset(); // frame start: the HUD's, particles', clouds' state
        assertEquals(AlphaTest1165.GL_GREATER, AlphaTest1165.glFunc());
        assertEquals(0.1F, AlphaTest1165.ref(), 1e-6F);
        AlphaTest1165.alphaFunc(AlphaTest1165.GL_GREATER, 0.4F);
        AlphaTest1165.enterRenderer();
        assertEquals(AlphaTest1165.GL_ALWAYS, AlphaTest1165.glFunc(), "a block entity's direct draw: no test");
        AlphaTest1165.enable();
        AlphaTest1165.enterRenderer(); // an entity drawn by that renderer
        assertEquals(AlphaTest1165.GL_ALWAYS, AlphaTest1165.glFunc());
        AlphaTest1165.leaveRenderer();
        assertEquals(AlphaTest1165.GL_GREATER, AlphaTest1165.glFunc(), "the outer renderer's own switch");
        assertEquals(0.1F, AlphaTest1165.ref(), 1e-6F);
        AlphaTest1165.leaveRenderer();
        assertEquals(AlphaTest1165.GL_GREATER, AlphaTest1165.glFunc());
        assertEquals(0.4F, AlphaTest1165.ref(), 1e-6F, "the state around the renderers");
        AlphaTest1165.leaveRenderer(); // unbalanced: ignored
        assertEquals(0.4F, AlphaTest1165.ref(), 1e-6F);
    }

    @Test
    void theModsCallsChangeIt() {
        AlphaTest1165.enterRenderer();
        AlphaTest1165.enable();
        AlphaTest1165.alphaFunc(AlphaTest1165.GL_GREATER, 0.5F);
        assertEquals(AlphaTest1165.GL_GREATER, AlphaTest1165.glFunc());
        assertEquals(0.5F, AlphaTest1165.ref(), 1e-6F);
        AlphaTest1165.defaultAlphaFunc();
        assertEquals(0.1F, AlphaTest1165.ref(), 1e-6F);
        AlphaTest1165.cap(false); // raw glDisable(GL_ALPHA_TEST)
        assertEquals(AlphaTest1165.GL_ALWAYS, AlphaTest1165.glFunc());
        AlphaTest1165.enable();
        AlphaTest1165.alphaFunc(42, 0.3F); // not a GL function: no test
        assertEquals(AlphaTest1165.GL_ALWAYS, AlphaTest1165.glFunc());
    }

    @Test
    void theCoreShadersOwnDiscardStandsForTheTestsItEquals() {
        // position_tex_color and the entity shaders: below 0.1 dropped
        assertTrue(FixedFunctionPrograms.sameAlphaTest(true, AlphaTest1165.GL_GREATER, 0.1F));
        assertTrue(FixedFunctionPrograms.sameAlphaTest(true, GL_GEQUAL, 0.1F));
        assertFalse(FixedFunctionPrograms.sameAlphaTest(true, AlphaTest1165.GL_ALWAYS, 0.0F), "no test keeps alpha 0 texels (a camera feed's sky)");
        assertFalse(FixedFunctionPrograms.sameAlphaTest(true, AlphaTest1165.GL_GREATER, 0.5F), "a stricter cutout drops more");
        assertFalse(FixedFunctionPrograms.sameAlphaTest(true, GL_LESS, 0.1F));
        // position_color and position_tex: only alpha 0 dropped, the same as no test
        assertTrue(FixedFunctionPrograms.sameAlphaTest(false, AlphaTest1165.GL_ALWAYS, 0.1F));
        assertTrue(FixedFunctionPrograms.sameAlphaTest(false, AlphaTest1165.GL_GREATER, 0.0F));
        assertTrue(FixedFunctionPrograms.sameAlphaTest(false, GL_NOTEQUAL, 0.0F));
        assertFalse(FixedFunctionPrograms.sameAlphaTest(false, AlphaTest1165.GL_GREATER, 0.1F), "a cutout on an untextured draw");
    }

    @Test
    void positionColorTexDiscardsLikePositionTexColor() {
        // 1.16's POSITION_COLOR_TEX (SecurityCraft's frame feed quad) is the layer's format in 1.20.1's order; its program drops alpha under 0.1, so
        // inside a block entity's renderer (no test) the fixed-function program draws it and the feed's alpha 0 sky stays
        var format = org.kylebeep.legacyconnector.v1_20_1.migrate.PositionColorTexClient1201.FORMAT;
        assertEquals(Boolean.TRUE, AlphaTest1165.coreCutoff(format));
        assertEquals(AlphaTest1165.coreCutoff(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR), AlphaTest1165.coreCutoff(format));
    }

    @Test
    void aModsOwnProgramIsTestedOnlyWhenTheModAskedForIt() {
        AlphaTest1165.reset();
        assertEquals(-1.0F, AlphaTest1165.ownProgramRef(), "the state the game leaves");
        AlphaTest1165.cap(true); // glEnable(GL_ALPHA_TEST) around the draw
        assertEquals(0.1F, AlphaTest1165.ownProgramRef(), 1e-6F);
        AlphaTest1165.alphaFunc(GL_LESS, 0.5F);
        assertEquals(-1.0F, AlphaTest1165.ownProgramRef(), "not a function the discard stands for");
        AlphaTest1165.defaultAlphaFunc();
        AlphaTest1165.cap(false);
        assertEquals(-1.0F, AlphaTest1165.ownProgramRef());
        AlphaTest1165.enable();
        AlphaTest1165.enterRenderer();
        assertEquals(-1.0F, AlphaTest1165.ownProgramRef());
        AlphaTest1165.leaveRenderer();
    }
}
