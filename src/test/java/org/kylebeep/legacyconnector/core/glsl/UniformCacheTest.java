package org.kylebeep.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.FloatBuffer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** When the value GL holds for a uniform counts as known, and when everything has to be sent again. */
class UniformCacheTest {
    private static final Object PROGRAM = new Object();
    private final UniformCache.Sent uniform = new UniformCache.Sent();

    @AfterEach
    void closed() {
        UniformCache.end();
        UniformCache.cleared();
        UniformCache.setSkipping(true);
    }

    /** One batch: the program bound (or believed bound already), the uniform uploaded, the program unbound. */
    private boolean batch(float value, boolean binds, boolean clears) {
        UniformCache.begin(PROGRAM, 7);
        if (binds) UniformCache.binding(7);
        boolean skipped = upload(value);
        UniformCache.end();
        if (clears) UniformCache.cleared();
        return skipped;
    }

    private boolean upload(float value) {
        return uniform.skip(PROGRAM, null, FloatBuffer.wrap(new float[] {value, 1}));
    }

    @Test
    void onlyAnUnchangedValueIsLeftOut() {
        assertFalse(batch(1, true, true));
        assertTrue(batch(1, true, true));
        assertFalse(batch(2, true, true));
        assertTrue(batch(2, true, true));
        assertFalse(batch(1, true, true));
        assertTrue(batch(1, true, true));
        assertFalse(batch(0.0F, true, true));
        assertFalse(batch(-0.0F, true, true), "GL tells the two zeros apart");
    }

    @Test
    void aProgramOnlyBelievedBoundSendsAllAndIsNotRemembered() {
        batch(1, true, true);
        assertFalse(batch(1, false, true));
        assertFalse(batch(1, true, true));
        assertTrue(batch(1, true, true));
    }

    @Test
    void anotherProgramBoundInsteadDoesNotCount() {
        batch(1, true, true);
        UniformCache.begin(PROGRAM, 7);
        UniformCache.binding(7);
        UniformCache.binding(9);
        assertFalse(upload(1));
    }

    @Test
    void aProgramLeftBoundMayHaveBeenWrittenTo() {
        batch(1, true, true);
        assertTrue(batch(1, true, false));
        assertFalse(batch(1, true, true));
        assertTrue(batch(1, true, true));
    }

    @Test
    void foreignCallsEndWhatIsKnown() {
        batch(1, true, false);
        UniformCache.foreign(false);
        UniformCache.cleared();
        assertFalse(batch(1, true, true), "written to while left bound");
        UniformCache.foreign(false);
        assertTrue(batch(1, true, true), "the program was not bound then");
        UniformCache.rawProgram();
        assertFalse(batch(1, true, true));
    }

    /** A batch with something happening between its own upload and the draw. */
    private void during(Runnable what) {
        UniformCache.begin(PROGRAM, 7);
        UniformCache.binding(7);
        upload(1);
        what.run();
        UniformCache.end();
        UniformCache.cleared();
    }

    @Test
    void aForeignCallInsideApplyIsToldFromTheOwnOnes() {
        during(() -> UniformCache.foreign(true));
        assertTrue(batch(1, true, true), "a texture unit");
        during(() -> {
            UniformCache.sending(true);
            UniformCache.foreign(false);
            UniformCache.sending(false);
        });
        assertTrue(batch(1, true, true), "the program's own uniform");
        during(() -> UniformCache.foreign(false));
        assertFalse(batch(1, true, true), "a hook's");
        assertTrue(batch(1, true, true));
    }

    @Test
    void integersAreAlwaysSent() {
        for (int i = 0; i < 3; i++) {
            UniformCache.begin(PROGRAM, 7);
            UniformCache.binding(7);
            assertFalse(uniform.skip(PROGRAM, java.nio.IntBuffer.wrap(new int[] {1}), null));
            UniformCache.end();
            UniformCache.cleared();
        }
    }

    @Test
    void aProgramDeletedOrLinkedEndsWhatIsKnown() {
        batch(1, true, true);
        UniformCache.programsChanged();
        assertFalse(batch(1, true, true));
        assertTrue(batch(1, true, true));
    }

    @Test
    void anUploadOutsideItsProgramIsSentAndForgotten() {
        batch(1, true, true);
        assertFalse(upload(1));
        assertFalse(batch(1, true, true));
    }

    @Test
    void skippingOffStillRemembers() {
        UniformCache.setSkipping(false);
        assertFalse(batch(1, true, true));
        assertFalse(batch(1, true, true));
        UniformCache.setSkipping(true);
        assertTrue(batch(1, true, true));
    }
}
