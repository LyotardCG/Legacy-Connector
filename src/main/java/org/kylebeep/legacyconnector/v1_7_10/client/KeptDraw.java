package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.List;

/**
 * A draw a mod keeps in a vertex buffer object and repeats every frame, on the GPU like the lists of {@link BakedLists}. A mod draws one buffer under
 * several states in a frame (The Betweenlands' mirror world: for the stencil, then in colour), so there is a copy per state. GL drew a buffer's quads in
 * their order and never sorted them, so the copies are not sorted either.
 */
public final class KeptDraw {
    /** Copies kept at once; the oldest goes when a further state comes. */
    static final int MAX_COPIES = 8;
    /** Copies made before the draw may be given up, and the draws each of them has to be good for. */
    static final int MIN_BAKES = 6, DRAWS_PER_BAKE = 6;
    /** Draws of data that stays the same after which a draw given up while its data changed all the time gets another chance. */
    static final int RETRY = 120;

    /** Makes and draws the copies; {@link BakedLists} in the game. */
    interface Copies<K, C> {
        boolean matches(C copy, K state);

        /** The copy for the state, or null when the draw cannot be kept. */
        C make(K state);

        void release(C copy);
    }

    /** Which copy a draw under a state uses. */
    static final class Store<K, C> {
        private final Copies<K, C> copies;
        private final List<C> kept = new ArrayList<>();
        private int draws, bakes;
        /** The draws of the data as it is now. */
        private int sinceChange;
        private boolean off, changed;

        Store(Copies<K, C> copies) {
            this.copies = copies;
        }

        /** The copy for this draw, or null when it has to be written out: the first draw of the data, and once copies turn out useless. */
        C get(K state) {
            sinceChange++;
            if (off) {
                if (!changed || sinceChange < RETRY) return null;
                off = changed = false;
                draws = bakes = 0;
            }
            draws++;
            for (C c : kept) {
                if (copies.matches(c, state)) return c;
            }
            if (sinceChange < 2) return null;
            if (bakes >= MIN_BAKES && bakes * DRAWS_PER_BAKE > draws) {
                giveUp();
                return null;
            }
            if (kept.size() >= MAX_COPIES) copies.release(kept.remove(0));
            bakes++;
            C made = copies.make(state);
            if (made == null) giveUp();
            else kept.add(made);
            return made;
        }

        private void giveUp() {
            off = true;
            changed = false;
            release();
        }

        /** The data is another: its copies go, what they cost so far still counts (a buffer filled anew every frame must not be copied every frame). */
        void change() {
            release();
            sinceChange = 0;
            changed = true;
        }

        void release() {
            for (C c : kept) copies.release(c);
            kept.clear();
        }
    }

    private LegacyVertices.Snapshot draw;
    private final Store<RenderContext.BakeState, DisplayLists.Entry> store =
            new Store<>(BakedLists.keeping(new Runnable[] {() -> LegacyVertices.emit(draw)}));

    /** Draws {@code data} from its copy for the current state; false when nothing was drawn and the caller has to write it out. */
    public boolean draw(LegacyVertices.Snapshot data) {
        if (data != draw) {
            if (draw != null) store.change();
            draw = data;
        }
        return BakedLists.drawKept(store);
    }

    /** The data is no longer needed: it changes, or the buffer is gone. */
    public void release() {
        store.change();
        draw = null;
    }
}
