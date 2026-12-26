package org.kylebeep.legacyconnector.core.client;

import java.util.ArrayList;
import java.util.List;

/**
 * LWJGL 2's queue of mouse events that wait to be taken with {@code Mouse.next()}. In the old game the open screen took them once a tick, and a mod that
 * asked earlier had them instead: tabs drawn beside a screen, an overlay over another mod's machine. Today the game hands an event to the screen at once.
 *
 * <ul>
 * <li>A mod that asks outside of drawing, or inside its screen's own {@code handleInput}, asks to have them first: from then on the screen's events wait
 * until the tick, as they did, and what the mod took the screen never sees.</li>
 * <li>A mod that asks while a screen is drawn (scrolling lists read the wheel that way) gets a copy, and the screen its event as always. In the old game
 * such a list also swallowed every click that came between two ticks; that is left out on purpose.</li>
 * </ul>
 *
 * <p>Nothing is kept or held back before a mod has asked for the first time.
 *
 * <p>Limits: while a mod asks at the start of every tick, the clicks of every screen wait for the tick, a modern mod's too (up to 50 ms). With no screen
 * open there is nothing in the queue: a mod that takes the game's own clicks with {@code next()} does not get them.
 */
public final class MouseQueue {
    /** The game's own. Used on the render thread only. */
    public static final MouseQueue GAME = new MouseQueue();

    private static final int MOST = 256;

    /** One event: position in window pixels from the bottom left, the button (-1 for the wheel) and the wheel's movement (120 a notch). */
    public static final class Event {
        public final int x;
        public final int y;
        public final int button;
        public final boolean pressed;
        public final int wheel;
        private Runnable toScreen;
        private boolean ticked;
        private boolean drawn;

        public Event(int x, int y, int button, boolean pressed, int wheel, Runnable toScreen) {
            this.x = x;
            this.y = y;
            this.button = button;
            this.pressed = pressed;
            this.wheel = wheel;
            this.toScreen = toScreen;
        }

        /** Whether the screen has had it. */
        public boolean seen() {
            return toScreen == null;
        }

        /** Hands it to the screen, once. */
        public void deliver() {
            Runnable to = toScreen;
            toScreen = null;
            if (to != null) to.run();
        }
    }

    private final List<Event> events = new ArrayList<>();
    private Event taken;
    private boolean asked;
    private boolean askedFirst;
    private boolean holds;
    private boolean drawing;
    private boolean moreInDraw;
    private boolean delivering;
    /** The screen whose handleInput runs, and the one that asks for its events itself. */
    private Object handling;
    private Object asksItself;
    private boolean askedInHandling;

    /** An event for the open screen: true when it waits (then the screen must not have it now). */
    public boolean arrived(Event event) {
        if (!asked || delivering) return false;
        boolean waits = holds || asksItself != null;
        if (!waits) event.toScreen = null;
        if (events.size() >= MOST) {
            Event oldest = events.remove(0);
            if (waits) run(oldest);
        }
        events.add(event);
        return waits;
    }

    /** {@code Mouse.next()}: takes the next event, which {@link #taken} then answers. */
    public boolean next() {
        asked = true;
        if (handling != null) askedInHandling = true;
        else if (!drawing) askedFirst = true;
        taken = null;
        for (int i = 0; i < events.size(); i++) {
            Event e = events.get(i);
            // while drawing only what the screen has had, else only what no tick has passed
            if (drawing ? !e.seen() : e.ticked) continue;
            events.remove(i);
            taken = e;
            break;
        }
        if (drawing) moreInDraw = taken != null;
        return taken != null;
    }

    /** The event taken last, null when none is being handled. */
    public Event taken() {
        return taken;
    }

    /** A client tick, after the mods' handlers of its start: the open screen has what is left, unless its own handleInput asks for it. */
    public void tick(Object screen) {
        if (asksItself != null && asksItself == screen) return;
        asksItself = null;
        deliver();
        holds = askedFirst;
        askedFirst = false;
        taken = null;
    }

    public void beginHandling(Object screen) {
        handling = screen;
        askedInHandling = false;
    }

    public void endHandling() {
        asksItself = askedInHandling ? handling : null;
        handling = null;
        deliver();
        taken = null;
    }

    /** The screen has everything that waits. */
    public void deliver() {
        for (Event e : List.copyOf(events)) {
            if (!events.contains(e)) continue; // a mod took it while the screen handled one before it
            e.ticked = true;
            run(e);
        }
        events.removeIf(e -> e.drawn);
    }

    private void run(Event e) {
        boolean outer = delivering;
        delivering = true;
        try {
            e.deliver();
        } finally {
            delivering = outer;
        }
    }

    /** Hands the taken event to the screen: a mod called the screen's handleMouseInput. */
    public void deliverTaken() {
        if (taken != null) run(taken);
    }

    public void beginDrawing() {
        drawing = true;
        moreInDraw = false;
    }

    /** What was there while a screen was drawn is gone after it, but for a list that takes one event a frame. */
    public void endDrawing() {
        if (!drawing) return;
        drawing = false;
        taken = null;
        if (moreInDraw) return;
        events.forEach(e -> e.drawn |= e.seen());
        events.removeIf(e -> e.drawn && e.ticked);
    }
}
