package legacyconnector.v1_12_2.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;

/** The client's answer to the server's keep-alive: the number it was sent. */
public class CPacketKeepAlive implements Packet<INetHandlerPlayServer> {
    private long key;

    public CPacketKeepAlive() {
    }

    public CPacketKeepAlive(long idIn) {
        this.key = idIn;
    }

    /** 1.8 to 1.11: the number was an int. */
    public CPacketKeepAlive(int idIn) {
        this((long) idIn);
    }

    public long getKey() {
        return key;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        key = buf.readLong();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeLong(key);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return new net.minecraft.network.protocol.common.ServerboundKeepAlivePacket(key);
    }

    /** Handled by the modern server as the modern packet. */
    @Override
    public void processPacket(INetHandlerPlayServer handler) {
    }
}
