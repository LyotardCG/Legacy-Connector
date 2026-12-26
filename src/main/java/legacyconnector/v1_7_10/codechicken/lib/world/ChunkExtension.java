package legacyconnector.v1_7_10.codechicken.lib.world;

import java.util.HashSet;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;
import legacyconnector.v1_7_10.net.minecraft.world.ChunkCoordIntPair;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;

/** What a mod keeps for a chunk: saved in the chunk's data, and told when the chunk comes, goes and is sent to players. */
public abstract class ChunkExtension {
    enum State { NEW, LOADED, UNLOADED }

    /** The view of the chunk the last event brought (1.7.10 had one object for as long as the chunk was loaded). */
    public Chunk chunk;
    public final ChunkCoordIntPair coord;
    public final WorldExtension world;
    public HashSet<EntityPlayerMP> watchedPlayers = new HashSet<>();
    volatile State state = State.NEW;

    public ChunkExtension(Chunk chunk, WorldExtension world) {
        this.chunk = chunk;
        this.coord = chunk.getChunkCoordIntPair();
        this.world = world;
    }

    public void loadData(NBTTagCompound tag) {
    }

    public void saveData(NBTTagCompound tag) {
    }

    public void load() {
    }

    public void unload() {
    }

    public final void sendPacketToPlayers(Packet packet) {
        for (EntityPlayerMP player : watchedPlayers) EntityPlayerMP.mcc$get$playerNetServerHandler(player).sendPacket(packet);
    }

    public final void watchPlayer(EntityPlayerMP player) {
        watchedPlayers.add(player);
        onWatchPlayer(player);
    }

    public void onWatchPlayer(EntityPlayerMP player) {
    }

    public final void unwatchPlayer(EntityPlayerMP player) {
        watchedPlayers.remove(player);
        onUnWatchPlayer(player);
    }

    public void onUnWatchPlayer(EntityPlayerMP player) {
    }

    public void sendUpdatePackets() {
    }

    @Override
    public int hashCode() {
        return coord.chunkXPos ^ coord.chunkZPos;
    }

    /** Equal to the extension of the same place, to its coordinates and to these packed in a long (x in the upper half). */
    @Override
    public boolean equals(Object o) {
        if (o instanceof ChunkExtension e) return e.coord.equals(coord);
        if (o instanceof Long l) return l == ((long) coord.chunkXPos << 32 | coord.chunkZPos);
        return coord.equals(o);
    }
}
