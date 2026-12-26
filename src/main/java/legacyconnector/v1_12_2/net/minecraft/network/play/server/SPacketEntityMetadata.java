package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.DataWatcher;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;

/**
 * An entity's data values, all of them or those that changed. The game's own values (flags, name, health ...) live in the modern entity and go out as its data;
 * the ones a mod added are sent by the layer with the entity.
 */
public class SPacketEntityMetadata implements Packet<INetHandlerPlayClient> {
    private int entityId;
    private List<EntityDataManager.DataEntry<?>> dataManagerEntries;
    private List<?> mcc$watched;
    private legacyconnector.v1_12_2.net.minecraft.entity.Entity mcc$entity;

    public SPacketEntityMetadata() {
    }

    /**
     * The original took the marks of the changed values away here, as this packet carried them. This one carries only the game's own values: a mod's are sent
     * by the layer, which needs the marks to know that there is something to send, so they stay.
     */
    public SPacketEntityMetadata(int entityIdIn, EntityDataManager dataManagerIn, boolean sendAll) {
        this.entityId = entityIdIn;
        this.mcc$entity = dataManagerIn.mcc$entity();
        this.dataManagerEntries = sendAll ? dataManagerIn.getAll() : dataManagerIn.mcc$peekDirty();
    }

    /** 1.8: the values of the entity's {@code dataWatcher}; the marks of the changed ones stay (see above). */
    public SPacketEntityMetadata(int entityIdIn, DataWatcher watcher, boolean sendAll) {
        this.entityId = entityIdIn;
        this.mcc$entity = watcher.mcc$owner();
        this.mcc$watched = sendAll ? watcher.getAllWatched() : watcher.mcc$peekChanged();
    }

    public int getEntityId() {
        return entityId;
    }

    public List<EntityDataManager.DataEntry<?>> getDataManagerEntries() {
        return dataManagerEntries;
    }

    /** 1.8's form of the values: {@code DataWatcher.WatchableObject}s, null for none. */
    public List<?> mcc$watched() {
        return mcc$watched;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        entityId = buf.readVarInt();
        dataManagerEntries = EntityDataManager.readEntries(buf);
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeVarInt(entityId);
        EntityDataManager.writeEntries(dataManagerEntries, buf);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        var e = mcc$entity == null ? null : mcc$entity.mcc$modern();
        var values = e == null ? null : e.getEntityData().getNonDefaultValues();
        return values == null ? null : new net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket(entityId, values);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleEntityMetadata(this);
    }
}
