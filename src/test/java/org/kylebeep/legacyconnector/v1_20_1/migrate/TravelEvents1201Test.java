package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The event of a player a teleporter is placing waits for the teleporter; nobody else's does. */
class TravelEvents1201Test {
    private final TravelEvents1201 events = new TravelEvents1201();
    private final List<String> log = new ArrayList<>();

    private boolean hold(String player, String event) {
        return events.hold(player, () -> log.add(event));
    }

    @Test
    void theTravellersEventWaits() {
        assertFalse(hold("a", "outside"));
        events.begin("a");
        assertTrue(hold("a", "one"));
        assertFalse(hold("b", "another player"));
        assertEquals(List.of(), log);
        events.end().forEach(Runnable::run);
        assertEquals(List.of("one"), log);
        assertFalse(hold("a", "outside"));
    }

    @Test
    void aTravelInsideATravel() {
        events.begin("a");
        events.begin("a");
        hold("a", "inner");
        events.end().forEach(Runnable::run);
        hold("a", "outer");
        events.begin("pig");
        assertTrue(hold("a", "outer too"));
        assertEquals(0, events.end().size());
        events.end().forEach(Runnable::run);
        assertEquals(List.of("inner", "outer", "outer too"), log);
    }
}
