package legacyconnector.vb1_7_3.net.minecraft.world;

/**
 * Beta's scheduled block tick (MCP {@code NextTickListEntry}). Two entries are equal when they name the same block at the same place; they are
 * ordered by their due time, then by their creation. The layer's own ticks are the native ones: mods that keep a tick list themselves use this.
 */
public class BlockEvent implements Comparable<Object> {
    private static long counter;

    public int x;
    public int y;
    public int z;
    public int blockId;
    public long ticks;
    private final long globalId;

    public BlockEvent(int x, int y, int z, int blockId) {
        // the integrated server and the client may both create entries: the original's plain counter would hand out a number twice
        synchronized (BlockEvent.class) {
            globalId = counter++;
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.blockId = blockId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BlockEvent event && x == event.x && y == event.y && z == event.z && blockId == event.blockId;
    }

    @Override
    public int hashCode() {
        return ((x * 1024 + z) * 128 + y) * 256 + blockId;
    }

    /** MCP {@code setScheduledTime}. */
    public BlockEvent get(long ticks) {
        this.ticks = ticks;
        return this;
    }

    public int compareTo(BlockEvent other) {
        int byTime = Long.compare(ticks, other.ticks);
        return byTime != 0 ? byTime : Long.compare(globalId, other.globalId);
    }

    @Override
    public int compareTo(Object other) {
        return compareTo((BlockEvent) other);
    }
}
