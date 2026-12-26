package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * An open legacy screen gets handleInput once a tick, before updateScreen: a map that clears its drag distance there stops when the mouse
 * stops. 1.7.10's screen needs a running game; the client scenario gcmap666 covers it.
 */
class ScreenTickOrderTest {
    static class Map1122 extends legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen {
        float position, translation, keys;

        @Override
        public void handleInput() throws java.io.IOException {
            translation = 0;
            super.handleInput();
        }

        @Override
        public void updateScreen() {
            translation += keys;
        }

        void frame() {
            position += translation;
        }
    }

    @Test
    void aDragStopsAndAHeldKeyMovesOn1122() {
        Map1122 map = new Map1122();
        map.translation = 5;
        map.frame();
        map.mcc$tick(() -> map);
        for (int i = 0; i < 10; i++) map.frame();
        assertEquals(5, map.position);
        map.keys = 2;
        map.mcc$tick(() -> map);
        map.frame();
        assertEquals(7, map.position);
    }
}
