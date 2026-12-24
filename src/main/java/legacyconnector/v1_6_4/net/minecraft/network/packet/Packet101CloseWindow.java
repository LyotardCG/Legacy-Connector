package legacyconnector.v1_6_4.net.minecraft.network.packet;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;

/** 1.6.4's close-window packet (client to server): the id of the window the player closed. */
public class Packet101CloseWindow extends Packet {
    public int windowId;

    public Packet101CloseWindow() {}

    public Packet101CloseWindow(int windowId) {
        this.windowId = windowId;
    }

    @Override
    public void readPacketData(DataInput in) throws IOException {
        windowId = in.readByte();
    }

    @Override
    public void writePacketData(DataOutput out) throws IOException {
        out.writeByte(windowId);
    }

    @Override
    public int getPacketSize() {
        return 1;
    }
}
