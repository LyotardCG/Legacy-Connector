package org.kylepitcock.legacyconnector.v1_20_1;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

/**
 * The client level's random as legacy handlers see it. On every thread it is the level's own random, untouched, except inside a legacy game event
 * handler that NeoForge runs on a thread Forge never ran it on ({@link LegacyThreads#inOffThreadHandler}): there it is a random of that thread's own.
 * A 1.19.2 item tooltip handler that places a block state for its text (which draws from the level's random) was written for the main thread; the
 * search tree now asks it from a worker, where the level's random belongs to another thread (a checked random throws, a plain one may be corrupted).
 */
public final class OffThreadRandom implements RandomSource {
    private final RandomSource level;
    private final Thread owner;
    private final ThreadLocal<RandomSource> own = ThreadLocal.withInitial(RandomSource::create);

    public OffThreadRandom(RandomSource level, Thread owner) {
        this.level = level;
        this.owner = owner;
    }

    /** The level's random, which the wrapper stands for. */
    public RandomSource level() {
        return level;
    }

    private RandomSource target() {
        if (Thread.currentThread() == owner || !LegacyThreads.inOffThreadHandler()) return level;
        return own.get();
    }

    @Override
    public RandomSource fork() {
        return target().fork();
    }

    @Override
    public PositionalRandomFactory forkPositional() {
        return target().forkPositional();
    }

    @Override
    public void setSeed(long seed) {
        target().setSeed(seed);
    }

    @Override
    public int nextInt() {
        return target().nextInt();
    }

    @Override
    public int nextInt(int bound) {
        return target().nextInt(bound);
    }

    @Override
    public long nextLong() {
        return target().nextLong();
    }

    @Override
    public boolean nextBoolean() {
        return target().nextBoolean();
    }

    @Override
    public float nextFloat() {
        return target().nextFloat();
    }

    @Override
    public double nextDouble() {
        return target().nextDouble();
    }

    @Override
    public double nextGaussian() {
        return target().nextGaussian();
    }
}
