package legacyconnector.v1_12_2.org.lwjgl.util;

import legacyconnector.v1_12_2.org.lwjgl.Sys;

/**
 * LWJGL 2's stopwatch (the same in 2.9.1 and 2.9.4). All timers read one shared time, which stands still until somebody calls {@link #tick}: a mod
 * that animates its screens with it ticks once a frame, so everything drawn in a frame sees the same time.
 */
public class Timer {
    private static final int QUERY_INTERVAL = 50;
    private static long resolution = Sys.getTimerResolution();
    private static int queryCount;
    private static long currentTime;

    private long startTime;
    private long lastTime;
    private boolean paused;

    static {
        tick();
    }

    /** A running timer at 0. */
    public Timer() {
        reset();
        resume();
    }

    /** The time in seconds; a paused timer keeps the last one that was read or set. */
    public float getTime() {
        if (!paused) lastTime = currentTime - startTime;
        return (float) ((double) lastTime / (double) resolution);
    }

    public boolean isPaused() {
        return paused;
    }

    /** Stops at the time that was last read or set, not at the time of this call (as the original). */
    public void pause() {
        paused = true;
    }

    public void reset() {
        set(0.0F);
    }

    public void resume() {
        paused = false;
        startTime = currentTime - lastTime;
    }

    public void set(float newTime) {
        long ticks = (long) ((double) newTime * (double) resolution);
        startTime = currentTime - ticks;
        lastTime = ticks;
    }

    /** Takes the clock's time for all timers. */
    public static void tick() {
        currentTime = Sys.getTime();
        queryCount++;
        if (queryCount > QUERY_INTERVAL) {
            queryCount = 0;
            resolution = Sys.getTimerResolution();
        }
    }

    @Override
    public String toString() {
        return "Timer[Time=" + getTime() + ", Paused=" + paused + "]";
    }
}
