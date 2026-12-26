package org.kylebeep.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A Forge 36 renderer factory is called once, and its renderer does not collect the layer event's layers over resource reloads. */
class KeptRenderers1165Test {
    @Test
    void theFactoryIsCalledOnce() {
        KeptRenderers1165.Slot<Object> slot = new KeptRenderers1165.Slot<>();
        int[] calls = {0};
        Object early = slot.get(() -> { calls[0]++; return new Object(); });
        assertSame(early, slot.get(() -> { calls[0]++; return new Object(); }));
        assertEquals(1, calls[0]);
    }

    @Test
    void aFailedOrEmptyCallIsTriedAgain() {
        KeptRenderers1165.Slot<String> slot = new KeptRenderers1165.Slot<>();
        assertThrows(IllegalStateException.class, () -> slot.get(() -> { throw new IllegalStateException("models are not there yet"); }));
        assertNull(slot.get(() -> null));
        assertEquals("made", slot.get(() -> "made"));
    }

    @Test
    void theEventsLayersAreReplacedByEachReload() {
        List<Object> layers = new ArrayList<>(List.of("own"));
        KeptRenderers1165.EventLayers<Object> known = new KeptRenderers1165.EventLayers<>();
        known.handedOut(layers); // read at client setup
        layers.add("setup");
        known.handedOut(layers); // the game's first build
        layers.add("event");
        known.eventDone(layers);
        assertEquals(List.of("own", "setup", "event"), layers);

        layers.add("later"); // a mod adding one in the world: 1.16 kept it
        known.handedOut(layers); // F3+T
        assertEquals(List.of("own", "setup", "later"), layers);
        layers.add("event again");
        known.eventDone(layers);
        known.handedOut(layers);
        assertEquals(List.of("own", "setup", "later"), layers);
    }
}
