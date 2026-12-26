package legacyconnector.v1_7_10.codechicken.lib.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;

/**
 * What a mod keeps for a world, with its {@link ChunkExtension}s. Those are found by coordinates: events may come from chunk workers and for chunks the world
 * does not hand out yet, and each brings a view of its own.
 */
public abstract class WorldExtension {
    public final World world;
    public HashMap<Chunk, ChunkExtension> chunkMap = new HashMap<>();
    private final Map<Long, ChunkExtension> byPlace = new ConcurrentHashMap<>();

    public WorldExtension(World world) {
        this.world = world;
    }

    public void load() {
    }

    public void unload() {
    }

    public void save() {
    }

    public void preTick() {
    }

    public void postTick() {
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private ChunkExtension at(Chunk chunk) {
        return byPlace.get(key(chunk.xPosition, chunk.zPosition));
    }

    protected final void addChunk(ChunkExtension extension) {
        Chunk chunk = extension.chunk;
        byPlace.put(key(chunk.xPosition, chunk.zPosition), extension);
        synchronized (chunkMap) {
            chunkMap.remove(chunk); // the key object is replaced too
            chunkMap.put(chunk, extension);
        }
    }

    protected final void loadChunk(Chunk chunk) {
        ChunkExtension e = at(chunk);
        if (e == null) return;
        e.chunk = chunk;
        addChunk(e);
        e.state = ChunkExtension.State.LOADED;
        e.load();
    }

    protected final void unloadChunk(Chunk chunk) {
        ChunkExtension e = at(chunk);
        if (e == null || e.state == ChunkExtension.State.UNLOADED) return;
        e.state = ChunkExtension.State.UNLOADED;
        e.unload();
    }

    protected final void loadChunkData(Chunk chunk, NBTTagCompound tag) {
        ChunkExtension e = at(chunk);
        if (e != null) e.loadData(tag);
    }

    protected final void saveChunkData(Chunk chunk, NBTTagCompound tag) {
        ChunkExtension e = at(chunk);
        if (e != null) e.saveData(tag);
    }

    protected final void remChunk(Chunk chunk) {
        byPlace.remove(key(chunk.xPosition, chunk.zPosition));
        synchronized (chunkMap) {
            chunkMap.remove(chunk);
        }
    }

    protected final void watchChunk(Chunk chunk, EntityPlayerMP player) {
        ChunkExtension e = at(chunk);
        if (e != null) e.watchPlayer(player);
    }

    protected final void unwatchChunk(Chunk chunk, EntityPlayerMP player) {
        ChunkExtension e = at(chunk);
        if (e != null) e.unwatchPlayer(player);
    }

    protected final void sendChunkUpdates(Chunk chunk) {
        ChunkExtension e = at(chunk);
        if (e != null) e.sendUpdatePackets();
    }

    /** Whether there is one for the chunk; one left from before the chunk was unloaded does not count. */
    public boolean containsChunk(Chunk chunk) {
        ChunkExtension e = at(chunk);
        return e != null && e.state != ChunkExtension.State.UNLOADED;
    }

    /** Null where no chunk is loaded. */
    public ChunkExtension getChunkExtension(int chunkXPos, int chunkZPos) {
        ChunkExtension e = byPlace.get(key(chunkXPos, chunkZPos));
        return e == null || e.state == ChunkExtension.State.UNLOADED ? null : e;
    }

    final boolean mcc$unloaded(Chunk chunk) {
        ChunkExtension e = at(chunk);
        return e != null && e.state == ChunkExtension.State.UNLOADED;
    }

    /**
     * Forgets the extensions whose chunk is gone: unloaded without being saved after it, or read from the save and never made part of the world (such a chunk
     * at the edge of the loaded area has no unload event).
     */
    final void mcc$sweep(java.util.function.Predicate<ChunkExtension> held) {
        List<ChunkExtension> gone = new ArrayList<>();
        for (ChunkExtension e : byPlace.values()) if (e.state != ChunkExtension.State.LOADED && !held.test(e)) gone.add(e);
        for (ChunkExtension e : gone) if (e.state != ChunkExtension.State.LOADED && at(e.chunk) == e) remChunk(e.chunk);
    }
}
