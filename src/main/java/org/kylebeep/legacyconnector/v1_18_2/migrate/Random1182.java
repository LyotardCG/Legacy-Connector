package org.kylebeep.legacyconnector.v1_18_2.migrate;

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

    /**
     * A 1.18.2 or older mod's cast {@code (WorldgenRandom) random} of a random the game handed it: a {@code Random} then, a {@code RandomSource} now.
     * The view of a {@code WorldgenRandom} answers that one, any other random a {@code WorldgenRandom} that draws from and seeds it.
     */
    public static net.minecraft.world.level.levelgen.WorldgenRandom worldgen(Object random) {
        if (random == null) return null;
        RandomSource source = source(random);
        return source instanceof net.minecraft.world.level.levelgen.WorldgenRandom w ? w : new net.minecraft.world.level.levelgen.WorldgenRandom(source);
    }

    /** What a supplier typed {@code Supplier<Random>} answered: the game's own suppliers give a {@code RandomSource}. */
    public static Random supplied(Object random) {
        return random instanceof RandomSource source ? random(source) : (Random) random;
    }

    public static RandomSource source(Random random) {
        if (random == null) return null;
        if (random instanceof AsRandom view) return view.current();
        return new AsSource(random);
    }

    /*
     * java.util.Random's methods that 1.18.2's WorldgenRandom (a Random then) inherited and 1.21.1's (a RandomSource) lacks: the bounded draws of
     * Java 17's RandomGenerator, nextBytes and nextExponential. They draw through the Random view, which shares the source's state, so a value is
     * what the method gives on a Random.
     */
    public static double nextDouble(RandomSource source, double bound) { return random(source).nextDouble(bound); }
    public static double nextDouble(RandomSource source, double origin, double bound) { return random(source).nextDouble(origin, bound); }
    public static float nextFloat(RandomSource source, float bound) { return random(source).nextFloat(bound); }
    public static float nextFloat(RandomSource source, float origin, float bound) { return random(source).nextFloat(origin, bound); }
    public static long nextLong(RandomSource source, long bound) { return random(source).nextLong(bound); }
    public static long nextLong(RandomSource source, long origin, long bound) { return random(source).nextLong(origin, bound); }
    public static double nextGaussian(RandomSource source, double mean, double stddev) { return random(source).nextGaussian(mean, stddev); }
    public static double nextExponential(RandomSource source) { return random(source).nextExponential(); }
    public static void nextBytes(RandomSource source, byte[] bytes) { random(source).nextBytes(bytes); }

    /** A Minecraft {@code RandomSource} as the {@code Random} 1.18.2 code expects. */
    public static Random random(RandomSource source) {
        if (source == null) return null;
        if (source instanceof AsSource view) return view.random;
        java.lang.ref.WeakReference<net.minecraft.world.level.Level> owner = LEVEL_RANDOMS.get(source);
        net.minecraft.world.level.Level level = owner == null ? null : owner.get();
        return new AsRandom(source, level == null ? null : () -> onOwnThread(level));
    }

    /**
     * The random of each loaded level. In 1.18.2 {@code Level.random} was a {@code java.util.Random}, safe to draw from on any thread, and mods do so
     * where 1.21.1 runs off the server thread (a spawn handler called while world generation places a structure's mobs on a generation worker). A
     * 1.21.1 level's {@code RandomSource} belongs to its thread: vanilla detects contention and C2ME rejects every access from another thread, and the
     * failed feature step left that chunk, and the server waiting for it, hanging. Off the level's thread, the {@code Random} view of a level's random
     * draws from a random of the calling thread instead; on its thread it is the level's random as before.
     */
    private static final java.util.Map<RandomSource, java.lang.ref.WeakReference<net.minecraft.world.level.Level>> LEVEL_RANDOMS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Registers each level's random when it loads (called once, while 1.18.2 mods are present). */
    public static void install() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Load e) -> {
            if (e.getLevel() instanceof net.minecraft.world.level.Level level) LEVEL_RANDOMS.put(level.random, new java.lang.ref.WeakReference<>(level));
        });
    }

    private static boolean onOwnThread(net.minecraft.world.level.Level level) {
        return !(level instanceof net.minecraft.server.level.ServerLevel server) || server.getServer().isSameThread();
    }

    /** A random of the calling thread, for draws from a level's random made off that level's thread. */
    private static final ThreadLocal<RandomSource> THREAD_RANDOM =
            ThreadLocal.withInitial(() -> RandomSource.create(java.util.concurrent.ThreadLocalRandom.current().nextLong()));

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
        /** For a level's random: whether the caller is on the level's thread (else the thread's own random is drawn from); null otherwise. */
        private final transient java.util.function.BooleanSupplier ownThread;

        AsRandom(RandomSource source) {
            this(source, null);
        }

        AsRandom(RandomSource source, java.util.function.BooleanSupplier ownThread) {
            super(0L);
            this.source = source;
            this.ownThread = ownThread;
        }

        /** The source a draw uses now. */
        RandomSource current() {
            return ownThread == null || ownThread.getAsBoolean() ? source : THREAD_RANDOM.get();
        }

        @Override
        public synchronized void setSeed(long seed) {
            // Random's constructor sets a seed before the fields are assigned
            if (source != null) current().setSeed(seed);
        }

        @Override
        protected int next(int bits) {
            return current().nextInt() >>> (32 - bits);
        }

        @Override
        public int nextInt() {
            return current().nextInt();
        }

        @Override
        public int nextInt(int bound) {
            return current().nextInt(bound);
        }

        @Override
        public long nextLong() {
            return current().nextLong();
        }

        @Override
        public boolean nextBoolean() {
            return current().nextBoolean();
        }

        @Override
        public float nextFloat() {
            return current().nextFloat();
        }

        @Override
        public double nextDouble() {
            return current().nextDouble();
        }

        @Override
        public synchronized double nextGaussian() {
            return current().nextGaussian();
        }
    }
}
