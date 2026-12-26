package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** #758: a generator that builds a tower once per world and notes it in a static flag gets no deep pass, which would use the flag up. */
class OneTimeFlagsTest {
    static class Tower {
        static boolean spawnTower = true;
        static int built;

        public void generate(int chunk) {
            surface();
        }

        private void surface() {
            if (spawnTower) {
                spawnTower = false;
                built++;
            }
        }
    }

    static class Guarded {
        static boolean running;

        public void generate(int chunk) {
            if (running) return;
            running = true;
            Tower.built++;
            running = false;
        }
    }

    static class Setting {
        static boolean ores = true;

        public void generate(int chunk) {
            if (ores) Tower.built++;
        }
    }

    static class SetElsewhere {
        static boolean late;

        public void generate(int chunk) {
            if (late) Tower.built++;
        }

        void started() {
            late = true;
        }
    }

    @Test
    void onlyTheOneTimeNoteCounts() {
        assertTrue(OneTimeFlags.has(Tower.class));
        assertFalse(OneTimeFlags.has(Guarded.class), "a guard against running inside itself");
        assertFalse(OneTimeFlags.has(Setting.class));
        assertFalse(OneTimeFlags.has(SetElsewhere.class), "not set while generating");
    }
}
