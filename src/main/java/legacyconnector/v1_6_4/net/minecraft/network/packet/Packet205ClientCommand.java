package legacyconnector.v1_6_4.net.minecraft.network.packet;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;

/** 1.6.4's client command packet (client to server): 1 respawn after death. */
public class Packet205ClientCommand extends Packet {
    public int forceRespawn;

    public Packet205ClientCommand() {}

    public Packet205ClientCommand(int forceRespawn) {
        this.forceRespawn = forceRespawn;
    }

    @Override
    public void readPacketData(DataInput in) throws IOException {
        forceRespawn = in.readByte();
    }

    @Override
    public void writePacketData(DataOutput out) throws IOException {
        out.writeByte(forceRespawn & 255);
    }

    @Override
    public int getPacketSize() {
        return 1;
    }
}
