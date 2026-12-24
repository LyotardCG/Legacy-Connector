package org.kylepitcock.legacyconnector.core.worldgen;

/**
 * Whether a generation region can serve a chunk without throwing.
 *
 * <p>{@code WorldGenRegion.hasChunk} only checks the distance from the region's center. {@code getChunk} also needs the neighbour to have
 * reached the status the current step depends on, and when it has not, it builds a full crash report before it throws. A crash report reads
 * the machine's hardware (on Linux it starts {@code lspci} and {@code lshw}), which takes from a fraction of a second to several seconds. A
 * legacy generator that read such a neighbour on every attempt held the server thread for seconds at a time. This check matches the one
 * {@code getChunk} makes, so callers treat such a chunk as not loaded, the way legacy generators saw a chunk that did not exist yet.
 */
public final class RegionChunks {
    private RegionChunks() {}

    /** True when {@code level.getChunk(cx, cz)} returns a chunk instead of throwing; for a level that is not a generation region, its {@code hasChunk}. */
    public static boolean readable(net.minecraft.world.level.LevelReader level, int cx, int cz) {
        // Forge 1.20.1: a region holds its chunks themselves and getChunk(cx, cz) asks for no status, so hasChunk is the whole check
        return level != null && level.hasChunk(cx, cz);
    }
}
