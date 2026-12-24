package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.DeltaTracker;

/**
 * Minecraft 1.16-1.20.1's client {@code Timer} is 1.21's {@code DeltaTracker.Timer} (mc-classes.tsv; its fields {@code partialTick} and
 * {@code tickDelta} are {@code deltaTickResidual} and {@code deltaTicks}, mc-members.tsv), so a mod reading the game's timer finds it. A mod that runs
 * its own clock (a preview level ticking beside the game) builds one with the old constructor and advances it with the old call.
 */
public final class Timer1201 {
    private Timer1201() {}

    /** {@code new Timer(ticksPerSecond, now)}: a timer at that rate; the old one had no tick-rate provider, so the rate is fixed. */
    public static DeltaTracker.Timer timer(float ticksPerSecond, long now) {
        return new DeltaTracker.Timer(ticksPerSecond, now, rate -> rate);
    }

    /** {@code timer.advanceTime(now)}: the whole ticks that passed; the old timer had no pause state, so game time always runs. */
    public static int advanceTime(DeltaTracker.Timer timer, long now) {
        return timer.advanceTime(now, true);
    }
}
