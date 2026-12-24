package legacyconnector.v1_6_4.net.minecraft.network.packet;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;

/** 1.6.4's held-slot packet (client to server): the hotbar slot the player selected (0-8). */
public class Packet16BlockItemSwitch extends Packet {
    public int id;

    public Packet16BlockItemSwitch() {}

    public Packet16BlockItemSwitch(int id) {
        this.id = id;
    }

    @Override
    public void readPacketData(DataInput in) throws IOException {
        id = in.readShort();
    }

    @Override
    public void writePacketData(DataOutput out) throws IOException {
        out.writeShort(id);
    }

    @Override
    public int getPacketSize() {
        return 2;
    }
}
