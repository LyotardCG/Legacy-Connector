package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** displayWidth/displayHeight as a mirror mod uses them: written for its picture, then the window's size written back. */
class LegacyDisplaySizeTest {
    @Test void aWrittenSizeHoldsUntilTheWindowsIsWrittenBack() {
        LegacyDisplaySize size = new LegacyDisplaySize();
        size.window(1920, 1080);
        assertEquals(1920, size.get(true));
        assertFalse(size.own());
        size.set(true, 64);
        size.set(false, 64);
        assertTrue(size.own());
        assertEquals(64, size.get(false));
        size.set(true, 1920);
        size.set(false, 1080);
        assertFalse(size.own());
        assertEquals(1080, size.get(false));
    }

    @Test void aResizedWindowForgetsIt() {
        LegacyDisplaySize size = new LegacyDisplaySize();
        size.window(1920, 1080);
        size.set(true, 64);
        size.window(1280, 720);
        assertFalse(size.own());
        assertEquals(1280, size.get(true));
    }
}
