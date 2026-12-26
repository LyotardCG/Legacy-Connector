package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GuiSessionPaceB173Test {
    @Test
    void aScreenIsDrawnOnceATickAndTakesSoManyInputs() {
        var pace = new GuiSessionsB173.Pace();
        for (int tick = 0; tick < 3; tick++) {
            int taken = 0, drawn = 0;
            for (int i = 0; i < 10_000; i++) {
                if (!pace.input(tick)) continue;
                taken++;
                if (pace.draw(tick)) drawn++;
            }
            assertEquals(GuiSessionsB173.Pace.MAX_INPUTS, taken);
            assertEquals(1, drawn);
        }
    }

    @Test
    void ordinaryInputIsTakenWhole() {
        var pace = new GuiSessionsB173.Pace();
        for (int tick = 0; tick < 100; tick++) for (int i = 0; i < 20; i++) assertTrue(pace.input(tick));
    }

    @Test
    void theDeadAndSpectatorsOnlyClose() {
        assertTrue(GuiSessionsB173.accepts(true, false, "press"));
        for (String action : new String[] {"press", "key", "tick", "attach", "resize"}) {
            assertFalse(GuiSessionsB173.accepts(false, false, action));
            assertFalse(GuiSessionsB173.accepts(true, true, action));
        }
        assertTrue(GuiSessionsB173.accepts(false, false, "close"));
        assertTrue(GuiSessionsB173.accepts(true, true, "close"));
    }
}
