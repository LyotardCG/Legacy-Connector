package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A list made while another one is being compiled (RenderGlobal's sky lists, when a mod's own list asks for the world renderer first). */
class NestedDisplayListTest {
    @Test
    void listBeingCompiledGoesOnAfterwards() {
        int outer = DisplayLists.generate(2);
        int[] ran = new int[2];
        DisplayLists.begin(outer, DisplayLists.GL_COMPILE);
        DisplayLists.record(() -> ran[0]++);
        DisplayLists.compile(outer + 1, () -> DisplayLists.record(() -> ran[1]++));
        assertTrue(DisplayLists.recording());
        DisplayLists.record(() -> ran[0]++);
        DisplayLists.end();
        assertFalse(DisplayLists.recording());
        DisplayLists.setBake(false); // baking needs a graphics context
        DisplayLists.call(outer);
        assertArrayEquals(new int[] {2, 0}, ran);
        DisplayLists.call(outer + 1);
        assertArrayEquals(new int[] {2, 1}, ran);
        DisplayLists.setBake(true);
    }
}
