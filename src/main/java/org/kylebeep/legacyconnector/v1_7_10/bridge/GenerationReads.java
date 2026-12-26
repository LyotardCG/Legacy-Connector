package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * What the block and biome reads of one 1.7.10 generator run have in common, looked up once ({@code perf.generationReads}). A generator reads
 * thousands of blocks in a tight loop, and every read asked again which generation region this thread works on, whether a deep pass shifts the
 * heights and by how much, whether the chunk can be read and which chunk object holds it: thread-locals and a counter all workers share. A run
 * holds its mod's lock, so slow reads also hold up every other worker that wants that mod.
 *
 * <p>It lives for one run of one thread on one region view ({@code World.mcc$beginReads}, {@code mcc$endReads}): it holds the region's chunks
 * strongly, and no object a mod keeps may do that afterwards. It answers only the plain case (a position inside the region's writable chunks and
 * inside the world, no block waiting for it) and says "not mine" for everything else, which then takes the ordinary path with the ordinary answer.
 * Blocks are not remembered, only the chunk objects: a write goes into the same chunk, so the next read sees it.
 */
public final class GenerationReads {
    /** Where the reads come from; the region in the game. */
    public interface Source {
        /** The chunk a read of the region would use, or null when the region cannot serve it. */
        ChunkAccess chunk(int cx, int cz);

        /** Whether blocks of an earlier run may wait for the chunk (they are read before what the chunk holds). */
        boolean waiting(int cx, int cz);

        /** Whether the block is rock of the deep layer (by tags, which is slow to ask for every block). */
        boolean deepslateHost(BlockState state);
    }

    private static final int BIOMES = 256;

    private final Thread thread = Thread.currentThread();
    private final LevelAccessor region;
    private final GenerationReads outer;
    private final Source source;
    private final IntSupplier waitingVersion;
    private final int minCx, minCz, shift, bottom, top;
    private final boolean deep;
    private final ChunkAccess[] chunks = new ChunkAccess[9];
    /** Per chunk: nothing waited for it when the queue was at version {@link #freeAt}. */
    private final boolean[] free = new boolean[9];
    private final int[] freeAt = new int[9];
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private boolean closed;
    private BlockState lastState;
    private boolean lastHost;
    private long[] biomeKeys;
    private Object[] biomes;

    /**
     * @param bottom the lowest modern height
     * @param top    one above the highest legacy height answered here
     * @param shift  modern height minus legacy height
     */
    public GenerationReads(LevelAccessor region, GenerationReads outer, Source source, IntSupplier waitingVersion, int centerX, int centerZ, int bottom, int top,
            boolean deep, int shift) {
        this.region = region;
        this.outer = outer;
        this.source = source;
        this.waitingVersion = waitingVersion;
        this.minCx = centerX - 1;
        this.minCz = centerZ - 1;
        this.bottom = bottom;
        this.top = top;
        this.deep = deep;
        this.shift = shift;
    }

    /** Whether the calling thread is the one of this run (a mod may use the same world object elsewhere meanwhile). */
    public boolean mine() {
        return Thread.currentThread() == thread;
    }

    public LevelAccessor region() {
        return region;
    }

    /** The reads that were active when this run began, or null. */
    public GenerationReads outer() {
        return outer;
    }

    public boolean deep() {
        return deep;
    }

    /** The heights this run was started with no longer hold (a deep pass began or ended inside it): it answers no block any more, nor do the runs around it. */
    public static void close(GenerationReads reads) {
        for (GenerationReads r = reads; r != null; r = r.outer) r.closed = true;
    }

    /** The block at a legacy position, or null when the ordinary path has to answer. */
    public BlockState state(int x, int y, int z) {
        int modern = y + shift;
        if (closed || modern < bottom || y >= top) return null;
        int cx = x >> 4, cz = z >> 4, dx = cx - minCx, dz = cz - minCz;
        if (dx < 0 || dx > 2 || dz < 0 || dz > 2) return null;
        int i = dx * 3 + dz;
        ChunkAccess chunk = chunks[i];
        if (chunk == null) {
            chunk = source.chunk(cx, cz);
            if (chunk == null) return null;
            chunks[i] = chunk;
        }
        if (!deep) { // a deep pass does not see waiting blocks (World.mcc$waitingInReach)
            int version = waitingVersion.getAsInt(); // before the look, so that a block queued meanwhile is looked for again
            if (!free[i] || freeAt[i] != version) {
                if (source.waiting(cx, cz)) return null;
                free[i] = true;
                freeAt[i] = version;
            }
        }
        return chunk.getBlockState(pos.set(x, modern, z));
    }

    /** {@link Source#deepslateHost}, remembered for the block read last: most neighbours in the ground are the same. */
    public boolean deepslateHost(BlockState state) {
        if (state != lastState) {
            lastHost = source.deepslateHost(state);
            lastState = state;
        }
        return lastHost;
    }

    /** Whether the column belongs to the chunk being generated: its biomes are the chunk's own, which a generator can change. */
    public boolean center(int x, int z) {
        return x >> 4 == minCx + 1 && z >> 4 == minCz + 1;
    }

    /** The legacy biome {@link #rememberBiome} got for a 4x4 cell outside the centre chunk in this run, or null. */
    public Object biome(int cellX, int cellZ) {
        if (biomes == null) return null;
        int slot = slot(cellX, cellZ);
        return biomeKeys[slot] == key(cellX, cellZ) ? biomes[slot] : null;
    }

    public void rememberBiome(int cellX, int cellZ, Object biome) {
        if (biomes == null) {
            biomeKeys = new long[BIOMES];
            biomes = new Object[BIOMES];
        }
        int slot = slot(cellX, cellZ);
        biomeKeys[slot] = key(cellX, cellZ);
        biomes[slot] = biome;
    }

    private static long key(int cellX, int cellZ) {
        return (long) cellX << 32 | cellZ & 0xFFFFFFFFL;
    }

    /** Neighbouring cells have slots of their own: 16 x 16 cells are 64 x 64 blocks. */
    private static int slot(int cellX, int cellZ) {
        return (cellX & 15) << 4 | cellZ & 15;
    }
}
