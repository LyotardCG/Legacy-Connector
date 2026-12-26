package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;

/**
 * 1.8: the size from which packets are compressed, changed in the middle of a game. 1.9 dropped the packet: compression is agreed on at login only, so
 * there is no modern packet and the server's own setting stays.
 */
public class S46PacketSetCompressionLevel implements Packet<INetHandlerPlayClient> {
    /** Private in the game; mods open it with an accessor. */
    public int threshold;

    public int getThreshold() {
        return threshold;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        threshold = buf.readVarInt();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeVarInt(threshold);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
    }
}
