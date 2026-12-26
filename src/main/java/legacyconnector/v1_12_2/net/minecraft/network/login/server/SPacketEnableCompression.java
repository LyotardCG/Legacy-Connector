package legacyconnector.v1_12_2.net.minecraft.network.login.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.login.INetHandlerLoginClient;

/** The size from which the connection compresses its packets. */
public class SPacketEnableCompression implements Packet<INetHandlerLoginClient> {
    private int compressionThreshold;

    public SPacketEnableCompression() {
    }

    public SPacketEnableCompression(int thresholdIn) {
        this.compressionThreshold = thresholdIn;
    }

    public int getCompressionThreshold() {
        return compressionThreshold;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        compressionThreshold = buf.readVarInt();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeVarInt(compressionThreshold);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return new net.minecraft.network.protocol.login.ClientboundLoginCompressionPacket(compressionThreshold);
    }

    @Override
    public void processPacket(INetHandlerLoginClient handler) {
        handler.handleEnableCompression(this);
    }
}
