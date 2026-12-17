package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.Random;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

/**
 * Minecraft 1.18.2 passed {@link Random} where 1.19 passes {@link RandomSource} (block ticks, world generation, models, {@code Mth}, entity and level
 * fields). The loader's 1.18.2 pass ({@code Random1182Pass}) converts at the boundary: a mod's {@code Random} going into a Minecraft method becomes a
 * {@code RandomSource} ({@link #source}), a {@code RandomSource} coming out of Minecraft (a field, a result, an overridden method's argument) becomes a
 * {@code Random} ({@link #random}). Both views share the state of the object they wrap, and converting back unwraps instead of nesting.
 */
public final class Random1182 {
    private Random1182() {}

    /** A mod's {@code Random} as the {@code RandomSource} a Minecraft method takes. */
    /**
     * The loader's conversion of a value 1.18.2 code typed as a {@code Random}: a Minecraft class that extended {@code Random} in 1.18.2
     * ({@code WorldgenRandom}) is a {@code RandomSource} on 1.21.1 already.
     */
    public static RandomSource source(Object random) {
        if (random instanceof RandomSource source) return source;
        return source((Random) random);
    }

    public static RandomSource source(Random random) {
        if (random == null) return null;
        if (random instanceof AsRandom view) return view.source;
        return new AsSource(random);
    }

    /** A Minecraft {@code RandomSource} as the {@code Random} 1.18.2 code expects. */
    public static Random random(RandomSource source) {
        if (source == null) return null;
        if (source instanceof AsSource view) return view.random;
        return new AsRandom(source);
    }

    /** A {@code RandomSource} that draws from a {@code java.util.Random}. */
    static final class AsSource implements RandomSource {
        final Random random;

        AsSource(Random random) {
            this.random = random;
        }

        @Override
        public RandomSource fork() {
            return new AsSource(new Random(random.nextLong()));
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            return new LegacyRandomSource(random.nextLong()).forkPositional();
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

    /** A {@code java.util.Random} that draws from a {@code RandomSource} (every public method of Random ends in these). */
    static final class AsRandom extends Random {
        private static final long serialVersionUID = 1L;
        final transient RandomSource source;

        AsRandom(RandomSource source) {
            super(0L);
            this.source = source;
        }

        @Override
        public synchronized void setSeed(long seed) {
            // Random's constructor sets a seed before the field is assigned
            if (source != null) source.setSeed(seed);
        }

        @Override
        protected int next(int bits) {
            return source.nextInt() >>> (32 - bits);
        }

        @Override
        public int nextInt() {
            return source.nextInt();
        }

        @Override
        public int nextInt(int bound) {
            return source.nextInt(bound);
        }

        @Override
        public long nextLong() {
            return source.nextLong();
        }

        @Override
        public boolean nextBoolean() {
            return source.nextBoolean();
        }

        @Override
        public float nextFloat() {
            return source.nextFloat();
        }

        @Override
        public double nextDouble() {
            return source.nextDouble();
        }

        @Override
        public synchronized double nextGaussian() {
            return source.nextGaussian();
        }
    }
}
