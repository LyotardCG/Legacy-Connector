package org.kylepitcock.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Hooks around one legacy mod's IMC event: queued until the platform reaches it, run at once after. */
class CrossImcPhaseTest {
    @Test
    void hooksRunAroundTheModsImcEvent() {
        List<String> seen = new ArrayList<>();
        CrossImc.beforeImc("test-family", "PhaseMod", () -> seen.add("before"));
        CrossImc.afterImc("test-family", "PhaseMod", () -> seen.add("after"));
        CrossImc.beforeImc("test-family", "OtherMod", () -> seen.add("other"));
        assertEquals(List.of(), seen);
        CrossImc.imcStarting("test-family", "phasemod");
        assertEquals(List.of("before"), seen);
        seen.add("event");
        CrossImc.imcDone("test-family", "phasemod");
        assertEquals(List.of("before", "event", "after"), seen);
        // too late for the phase: runs at once
        CrossImc.beforeImc("test-family", "PhaseMod", () -> seen.add("late before"));
        CrossImc.afterImc("test-family", "PhaseMod", () -> seen.add("late after"));
        assertEquals(List.of("before", "event", "after", "late before", "late after"), seen);
    }
}
