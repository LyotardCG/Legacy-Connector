package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Display list names, compiling and a list called while compiling another (DisplayLists1165); nothing here draws. */
class DisplayLists1165Test {
    private static Immediate1165.Batch batch() {
        return new Immediate1165.Batch(1, new float[Immediate1165.FLOATS * 2], 2, false, false, new float[] {1, 1, 1, 1}, false);
    }

    @Test
    void namesAreConsecutiveAndAListRecordsItsBatches() {
        assertEquals(0, DisplayLists1165.glGenLists(0), "GL answers 0 for an empty range");
        int first = DisplayLists1165.glGenLists(2);
        assertTrue(first > 0);
        assertTrue(DisplayLists1165.glIsList(first + 1));

        assertFalse(DisplayLists1165.record(batch()), "no list compiling: the batch is drawn");
        DisplayLists1165.glNewList(first, DisplayLists1165.GL_COMPILE);
        assertTrue(DisplayLists1165.compiling());
        assertTrue(DisplayLists1165.record(batch()), "GL_COMPILE: recorded, not drawn");
        DisplayLists1165.glEndList();
        assertFalse(DisplayLists1165.compiling());

        // a list called while compiling another becomes part of it (GL_COMPILE: nothing drawn now)
        DisplayLists1165.glNewList(first + 1, DisplayLists1165.GL_COMPILE);
        DisplayLists1165.glCallList(first);
        assertTrue(DisplayLists1165.record(batch()));
        DisplayLists1165.glEndList();

        DisplayLists1165.glNewList(first, DisplayLists1165.GL_COMPILE_AND_EXECUTE);
        assertFalse(DisplayLists1165.record(batch()), "GL_COMPILE_AND_EXECUTE: recorded and drawn");
        DisplayLists1165.glEndList();

        DisplayLists1165.glDeleteLists(first, 2);
        assertFalse(DisplayLists1165.glIsList(first));
        assertFalse(DisplayLists1165.glIsList(first + 1));
    }

    @Test
    void stateCallsAreRecordedInOrderAndRunWhenTheListIsCalled() {
        java.util.List<String> ran = new java.util.ArrayList<>();
        assertFalse(DisplayLists1165.recordState(() -> ran.add("x")), "no list compiling: the call runs now");
        int list = DisplayLists1165.glGenLists(1);
        DisplayLists1165.glNewList(list, DisplayLists1165.GL_COMPILE);
        assertTrue(DisplayLists1165.recordState(() -> ran.add("colour")), "GL_COMPILE: recorded, not run");
        assertTrue(DisplayLists1165.recordState(() -> ran.add("translate")));
        DisplayLists1165.glEndList();
        assertTrue(ran.isEmpty(), "nothing ran while compiling");

        // a recorded call that runs a state call again (as RawGl1165's do) is not recorded twice while the list plays
        int outer = DisplayLists1165.glGenLists(1);
        DisplayLists1165.glNewList(outer, DisplayLists1165.GL_COMPILE_AND_EXECUTE);
        DisplayLists1165.glCallList(list);
        DisplayLists1165.glEndList();
        assertEquals(java.util.List.of("colour", "translate"), ran, "GL_COMPILE_AND_EXECUTE: the called list ran once, in order");

        ran.clear();
        DisplayLists1165.glCallList(outer);
        assertEquals(java.util.List.of("colour", "translate"), ran, "the outer list holds the inner one's calls once");
        DisplayLists1165.glDeleteLists(list, 1);
        DisplayLists1165.glDeleteLists(outer, 1);
    }

    @Test
    void verticesBeforeTheFirstColourTakeTheCurrentOne() {
        float[] v = new float[Immediate1165.FLOATS * 3];
        for (int i = 0; i < 3; i++) v[i * Immediate1165.FLOATS + 3] = 0.5F; // red 0.5 when compiled
        v[2 * Immediate1165.FLOATS + 3] = 0.25F; // the third vertex's colour was set inside the batch
        Immediate1165.Batch b = new Immediate1165.Batch(4, v, 3, false, false, new float[] {0.25F, 0, 0, 0}, true, 2);
        Immediate1165.Batch drawn = Immediate1165.currentColour(b, new float[] {1, 0, 1, 1});
        for (int i = 0; i < 2; i++) {
            assertEquals(1, drawn.vertices()[i * Immediate1165.FLOATS + 3], "vertex " + i + " takes the current red");
            assertEquals(1, drawn.vertices()[i * Immediate1165.FLOATS + 5], "vertex " + i + " takes the current blue");
        }
        assertEquals(0.25F, drawn.vertices()[2 * Immediate1165.FLOATS + 3], "a colour set inside the batch stays");
        assertEquals(0.5F, b.vertices()[3], "the recorded batch is left as compiled");
    }
}
