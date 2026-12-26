package org.kylebeep.legacyconnector.client;

/**
 * What mods draw in their event after the level, counted for client scenarios: a picture without the drawing does not say whether no handler ran,
 * the handlers drew nothing, or what they drew was lost on its way to the screen. Render thread only.
 */
public final class WorldLastCount {
    private WorldLastCount() {}

    private static boolean inside;
    private static int events, draws;
    private static long vertices;

    /** Posts one version's event to the handlers that listen to it. */
    public static void during(Runnable post) {
        boolean outer = inside;
        inside = true;
        events++;
        try {
            post.run();
        } finally {
            inside = outer;
        }
    }

    /** A mesh goes to the GPU. */
    public static void drawn(int count) {
        if (!inside) return;
        draws++;
        vertices += count;
    }

    /** Counts from now. */
    public static void start() {
        events = draws = 0;
        vertices = 0;
    }

    /** Whether handlers were called since {@link #start}, and whether they sent vertices; the numbers follow. */
    public static String answer() {
        return "HANDLERS " + (events > 0 ? "called" : "none") + " VERTICES " + (vertices > 0 ? "sent" : "none") + " (" + events + " events, " + draws + " draws, "
                + vertices + " vertices)";
    }
}
