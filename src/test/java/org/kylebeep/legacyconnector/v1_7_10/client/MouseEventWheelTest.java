package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.org.lwjgl.input.Mouse;
import org.junit.jupiter.api.Test;

/** A mouse event that is no scroll has wheel 0, whatever was scrolled in screens before (#151: every turn of the view repeated a scroll step). */
class MouseEventWheelTest {
    @Test
    void aMovementHasNoWheel() {
        Mouse.getDWheel();
        Mouse.mcc$scrolled(-1);
        try {
            assertEquals(-120, Mouse.getEventDWheel());
            Mouse.mcc$setEventWheel(0, true);
            assertEquals(0, Mouse.getEventDWheel());
            Mouse.mcc$setEventWheel(0, false);
            assertEquals(-120, Mouse.getDWheel(), "polling still gets the scrolling");
        } finally {
            Mouse.mcc$setEventWheel(0, false);
            Mouse.getDWheel();
        }
    }
}
