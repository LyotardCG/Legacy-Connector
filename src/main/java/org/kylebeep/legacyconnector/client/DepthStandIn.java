package org.kylebeep.legacyconnector.client;

/**
 * When {@link WorldLastDepth} copies depth buffers. Each copy is a full-screen one, and most handlers draw something only now and then (a held item's
 * outline, a beam), so a frame in which none of them draws has no copy at all: the depth is kept for the handlers only while one of them has drawn
 * lately, and put in place at the first thing one of them draws. The first frame of a drawing after a pause is drawn against the real depth.
 */
final class DepthStandIn {
    /** Frames without a drawing after which the depth is no longer kept. */
    static final int KEEP = 100;

    interface Copies {
        /** Keeps the depth as it is now, for the handlers; false when it cannot. */
        boolean keep();

        /** Puts the kept depth in place of the real one; false when it cannot. */
        boolean putIn();

        /** Puts the real one back. */
        void putBack();
    }

    private final Copies copies;
    private int quiet = KEEP;
    private boolean kept, waiting, in;

    DepthStandIn(Copies copies) {
        this.copies = copies;
    }

    /** A new frame, right before its translucent layer. */
    void frame(boolean possible) {
        if (quiet < KEEP) quiet++;
        kept = possible && quiet < KEEP && copies.keep();
    }

    /** A handler is about to draw. */
    void drawing() {
        if (!waiting) return;
        waiting = false;
        quiet = 0;
        in = kept && copies.putIn();
    }

    /** Runs handlers, then {@code finish}, which draws what they left batched. */
    void draw(Runnable handlers, Runnable finish) {
        waiting = true;
        in = false;
        try {
            handlers.run();
        } finally {
            waiting = false;
            try {
                finish.run();
            } finally {
                if (in) copies.putBack();
                in = false;
            }
        }
    }
}
