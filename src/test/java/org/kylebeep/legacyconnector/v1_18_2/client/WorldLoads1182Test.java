package org.kylebeep.legacyconnector.v1_18_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** The way of a world through 1.18.2's {@code doLoadLevel}: let through, stopped by a hook, and taken again by the mod's own call. */
class WorldLoads1182Test {
    /** The method with one mod's hook at its head: it stops the world while {@code broken}. */
    private static final class Host implements WorldLoads1182.Host {
        final WorldLoads1182 loads = new WorldLoads1182();
        final List<String> log = new ArrayList<>();
        boolean broken;
        ExperimentalDialogType1182 changed;

        @Override
        public WorldLoads1182 legacyconnector$worldLoads() {
            return loads;
        }

        @Override
        public void legacyconnector$doLoadLevel(String levelId, Function<?, ?> dataPacks, Function<?, ?> worldData, boolean safeMode, ExperimentalDialogType1182 dialog,
                boolean creating) {
            log.add("hook " + levelId + " " + dialog + " " + creating);
            if (broken) return;
            loads.body(levelId, changed == null ? dialog : changed, creating, asks -> log.add("open " + levelId + " " + asks));
        }

        /** 1.21.1's own way, which asks the method first and is taken again from its start. */
        void way(String levelId, boolean creating) {
            Consumer<Boolean> again = asks -> way(levelId, creating);
            if (loads.pass(this, levelId, creating, again)) log.add("goes on " + levelId + " " + loads.asks());
        }

        void call(String levelId, ExperimentalDialogType1182 dialog, boolean creating) {
            legacyconnector$doLoadLevel(levelId, null, null, false, dialog, creating);
        }
    }

    @Test
    void aWorldNoHookStopsGoesOn() {
        Host h = new Host();
        h.way("a", false);
        h.way("b", true);
        assertEquals(List.of("hook a BACKUP false", "goes on a true", "hook b CREATE true", "goes on b true"), h.log);
    }

    @Test
    void aStoppedWorldGoesOnWhenTheModCallsTheMethodAgain() {
        for (boolean creating : new boolean[] {false, true}) {
            Host h = new Host();
            h.broken = true;
            h.way("a", creating);
            assertEquals(1, h.log.size());
            h.call("a", ExperimentalDialogType1182.CREATE, creating);   // still broken: the hook stops it once more, and the way is kept
            assertEquals(2, h.log.size());
            h.broken = false;
            h.call("a", ExperimentalDialogType1182.CREATE, creating);
            // the hook ran for the mod's call, not again for the way it took
            assertEquals(4, h.log.size(), h.log.toString());
            assertTrue(h.log.get(3).startsWith("goes on a"));
            h.way("a", creating);
            assertEquals("hook a " + (creating ? "CREATE true" : "BACKUP false"), h.log.get(4));
        }
    }

    @Test
    void aCallOfItsOwnOpensTheWorldAndNoneTurnsTheQuestionOff() {
        Host h = new Host();
        h.call("saved", ExperimentalDialogType1182.NONE, false);
        assertEquals("open saved false", h.log.get(1));
        h.changed = ExperimentalDialogType1182.NONE;
        h.way("a", false);
        assertEquals("goes on a false", h.log.get(3));
        assertThrows(UnsupportedOperationException.class, () -> h.call("new", ExperimentalDialogType1182.CREATE, true));
        assertFalse(h.log.contains("open new true"));
    }
}
