package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MouseQueueTest {
    private final MouseQueue queue = new MouseQueue();
    private final List<String> screen = new ArrayList<>();
    private final List<String> mod = new ArrayList<>();
    private final Object open = new Object();

    /** The game has an event for the open screen. */
    private void event(int button, boolean pressed, int wheel) {
        String name = button >= 0 ? (pressed ? "press" : "release") + button : "wheel" + wheel;
        if (!queue.arrived(new MouseQueue.Event(10, 20, button, pressed, wheel, () -> screen.add(name)))) screen.add(name);
    }

    private void drain() {
        while (queue.next()) {
            var e = queue.taken();
            mod.add(e.button >= 0 ? (e.pressed ? "press" : "release") + e.button : "wheel" + e.wheel);
        }
        assertNull(queue.taken());
    }

    private void draw(Runnable inside) {
        queue.beginDrawing();
        inside.run();
        queue.endDrawing();
    }

    @Test
    void nothingIsKeptBeforeAModAsks() {
        event(0, true, 0);
        event(-1, false, 120);
        assertEquals(List.of("press0", "wheel120"), screen);
        drain();
        assertEquals(List.of(), mod);
    }

    /** Tabs beside a screen: asked at the start of every tick, before the screen. */
    @Test
    void whoAsksBeforeTheScreenHasTheEventsAlone() {
        drain();
        queue.tick(open);
        event(0, true, 0);
        event(0, false, 0);
        assertEquals(List.of(), screen);
        assertTrue(queue.next());
        assertFalse(queue.taken().seen());
        assertEquals(0, queue.taken().button);
        // not the tab: passed on to the screen, once
        assertTrue(queue.next());
        queue.deliverTaken();
        queue.deliverTaken();
        assertEquals(List.of("release0"), screen);
        assertFalse(queue.next());
        queue.tick(open);
        assertEquals(List.of("release0"), screen);
    }

    @Test
    void theScreenHasAtTheTickWhatNobodyTook() {
        drain();
        queue.tick(open);
        event(1, true, 0);
        queue.tick(open); // nobody asked in this tick: the next events do not wait
        assertEquals(List.of("press1"), screen);
        event(1, false, 0);
        assertEquals(List.of("press1", "release1"), screen);
    }

    /** A list that reads the wheel while it is drawn. */
    @Test
    void aListGetsTheWheelAndTheScreenItsClicks() {
        draw(this::drain);
        queue.tick(open);
        event(-1, false, -120);
        event(0, true, 0);
        assertEquals(List.of("wheel-120", "press0"), screen);
        queue.tick(open); // a tick between the event and the picture does not take it away
        draw(() -> {
            assertTrue(queue.next());
            assertTrue(queue.taken().seen(), "the screen has had it");
            assertEquals(-120, queue.taken().wheel);
            drain();
        });
        assertEquals(List.of("press0"), mod);
        assertEquals(List.of("wheel-120", "press0"), screen);
        draw(this::drain);
        assertEquals(List.of("press0"), mod, "each once");
    }

    @Test
    void aListThatTakesOneEventAFrameGetsAll() {
        draw(() -> assertFalse(queue.next()));
        event(-1, false, 120);
        event(-1, false, 240);
        queue.tick(open);
        draw(() -> {
            assertTrue(queue.next());
            assertEquals(120, queue.taken().wheel);
        });
        draw(() -> {
            assertTrue(queue.next());
            assertEquals(240, queue.taken().wheel);
        });
        draw(() -> assertFalse(queue.next()));
    }

    /** A screen whose own handleInput loops over the queue. */
    @Test
    void aScreenThatAsksInItsOwnInputMethod() {
        queue.beginHandling(open);
        drain();
        queue.endHandling();
        event(0, true, 0);
        queue.tick(open);
        assertEquals(List.of(), screen, "waits for the screen's own method, not only for the tick");
        queue.beginHandling(open);
        drain();
        queue.endHandling();
        assertEquals(List.of("press0"), mod);
        assertEquals(List.of(), screen);
        event(0, false, 0);
        Object other = new Object();
        queue.tick(other);
        assertEquals(List.of("release0"), screen, "another screen is open: it has what was left");
        event(2, true, 0);
        assertEquals(List.of("release0", "press2"), screen);
    }

    @Test
    void anEventHandedOnIsNotQueuedAgain() {
        drain();
        queue.tick(open);
        var again = new MouseQueue.Event(1, 2, 0, true, 0, () -> screen.add("again"));
        assertTrue(queue.arrived(new MouseQueue.Event(1, 2, 0, true, 0, () -> {
            assertFalse(queue.arrived(again), "the game asks everybody once more when it hands the event on");
            screen.add("press");
        })));
        queue.tick(open);
        assertEquals(List.of("press"), screen);
        assertSame(null, queue.taken());
    }

    /** The first click opens a mod's screen that empties the queue, as many did so that the click does not reach them. */
    @Test
    void whatAModTakesWhileTheScreenHandlesAnEventIsNotHandedOn() {
        drain();
        queue.tick(open);
        assertTrue(queue.arrived(new MouseQueue.Event(1, 2, 0, true, 0, () -> {
            screen.add("first");
            drain();
        })));
        event(0, false, 0);
        queue.tick(open);
        assertEquals(List.of("first"), screen);
        assertEquals(List.of("release0"), mod);
    }
}
