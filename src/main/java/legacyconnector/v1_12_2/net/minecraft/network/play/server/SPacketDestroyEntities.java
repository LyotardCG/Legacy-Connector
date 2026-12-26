package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;

/** Entities leave the client's world. */
public class SPacketDestroyEntities implements Packet<INetHandlerPlayClient> {
    private int[] entityIDs;

    public SPacketDestroyEntities() {
    }

    public SPacketDestroyEntities(int... entityIdsIn) {
        entityIDs = entityIdsIn;
    }

    public int[] getEntityIDs() {
        return entityIDs;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        entityIDs = new int[buf.readVarInt()];
        for (int i = 0; i < entityIDs.length; i++) entityIDs[i] = buf.readVarInt();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeVarInt(entityIDs.length);
        for (int id : entityIDs) buf.writeVarInt(id);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleDestroyEntities(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return entityIDs == null ? null : new net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket(entityIDs);
    }
}
