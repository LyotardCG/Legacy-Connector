package legacyconnector.v1_12_2.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;

/** The client's answer to a refused container click. */
public class CPacketConfirmTransaction implements Packet<INetHandlerPlayServer> {
    private int windowId;
    private short uid;
    private boolean accepted;

    public CPacketConfirmTransaction() {
    }

    public CPacketConfirmTransaction(int windowIdIn, short uidIn, boolean acceptedIn) {
        windowId = windowIdIn;
        uid = uidIn;
        accepted = acceptedIn;
    }

    public int getWindowId() {
        return windowId;
    }

    public short getUid() {
        return uid;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        windowId = buf.readByte();
        uid = buf.readShort();
        accepted = buf.readByte() != 0;
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeByte(windowId);
        buf.writeShort(uid);
        buf.writeByte(accepted ? 1 : 0);
    }

    @Override
    public void processPacket(INetHandlerPlayServer handler) {
        handler.processConfirmTransaction(this);
    }

    // no mcc$modern(): the game numbers container states instead of confirming single clicks, so there is nothing to send
}
