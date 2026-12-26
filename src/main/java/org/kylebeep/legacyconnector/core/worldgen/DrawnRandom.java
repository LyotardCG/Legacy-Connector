package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Random;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

/**
 * A mod's own {@link Random} as the random of a modern feature. An old generator hands one random from step to step, and each step goes on where the one
 * before stopped. A feature that got a new random seeded from it took two numbers whatever it did, and everything placed after it in that chunk came out
 * at other places than in the original. Drawn from directly, a feature that still works as its predecessor did (the dungeon) leaves the random where
 * that one left it. The bounded and floating draws of both classes are the same arithmetic.
 */
public final class DrawnRandom implements RandomSource {
    private final Random random;

    private DrawnRandom(Random random) {
        this.random = random;
    }

    /** {@code random} as a modern random source. */
    public static RandomSource of(Random random) {
        return new DrawnRandom(random);
    }

    @Override
    public RandomSource fork() {
        return new LegacyRandomSource(random.nextLong());
    }

    @Override
    public PositionalRandomFactory forkPositional() {
        return new LegacyRandomSource.LegacyPositionalRandomFactory(random.nextLong());
    }

    @Override
    public void setSeed(long seed) {
        random.setSeed(seed);
    }

    @Override
    public int nextInt() {
        return random.nextInt();
    }

    @Override
    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    @Override
    public long nextLong() {
        return random.nextLong();
    }

    @Override
    public boolean nextBoolean() {
        return random.nextBoolean();
    }

    @Override
    public float nextFloat() {
        return random.nextFloat();
    }

    @Override
    public double nextDouble() {
        return random.nextDouble();
    }

    @Override
    public double nextGaussian() {
        return random.nextGaussian();
    }
}
