package legacyconnector.v1_6_4.net.minecraft.network.packet;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import legacyconnector.v1_6_4.forward.Packets164;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C12PacketUpdateSign;
import legacyconnector.v1_7_10.net.minecraft.network.play.server.S33PacketUpdateSign;
import net.minecraft.server.level.ServerPlayer;

/** 1.6.4's sign packet: a sign's position and its four lines. The client sends it when it closes the edit screen, the server to show a sign. */
public class Packet130UpdateSign extends Packet {
    public int xPosition;
    public int yPosition;
    public int zPosition;
    public String[] signLines;

    public Packet130UpdateSign() {}

    /** The lines are copied: later edits of the array do not reach the packet. */
    public Packet130UpdateSign(int x, int y, int z, String[] lines) {
        this.xPosition = x;
        this.yPosition = y;
        this.zPosition = z;
        this.signLines = new String[] {lines[0], lines[1], lines[2], lines[3]};
    }

    @Override
    public void readPacketData(DataInput in) throws IOException {
        xPosition = in.readInt();
        yPosition = in.readShort();
        zPosition = in.readInt();
        signLines = new String[4];
        for (int i = 0; i < 4; i++) signLines[i] = Packets164.readString(in, 15);
    }

    @Override
    public void writePacketData(DataOutput out) throws IOException {
        out.writeInt(xPosition);
        out.writeShort(yPosition);
        out.writeInt(zPosition);
        for (int i = 0; i < 4; i++) Packets164.writeString(signLines[i], out);
    }

    @Override
    public int getPacketSize() {
        int size = 0;
        for (int i = 0; i < 4; i++) size += signLines[i].length();
        return size;
    }

    @Override
    public void mcc$sendToServer() {
        new C12PacketUpdateSign(xPosition, yPosition, zPosition, signLines).mcc$sendToServer();
    }

    @Override
    public void mcc$send(ServerPlayer player) {
        new S33PacketUpdateSign(xPosition, yPosition, zPosition, signLines).mcc$send(player);
    }
}
