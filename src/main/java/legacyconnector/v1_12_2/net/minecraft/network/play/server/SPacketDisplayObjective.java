package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.ScoreObjective;

/** The objective a display slot shows (0 player list, 1 sidebar, 2 below the name, 3 to 18 the sidebar of a team colour), empty for none. */
public class SPacketDisplayObjective implements Packet<INetHandlerPlayClient> {
    private int position;
    private String scoreName;

    public SPacketDisplayObjective() {
    }

    public SPacketDisplayObjective(int positionIn, ScoreObjective objective) {
        position = positionIn;
        scoreName = objective == null ? "" : objective.getName();
    }

    public int getPosition() {
        return position;
    }

    public String getName() {
        return scoreName;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        position = buf.readByte();
        scoreName = buf.readString(16);
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeByte(position);
        buf.writeString(scoreName);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleDisplayObjective(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        if (scoreName == null || position < 0 || position > 18) return null; // 1.12.2's scoreboard had no place for other numbers
        return org.kylebeep.legacyconnector.v1_12_2.bridge.PacketCodec1122.read(net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket.STREAM_CODEC, b -> {
            b.writeVarInt(position);
            b.writeUtf(scoreName);
        });
    }
}
