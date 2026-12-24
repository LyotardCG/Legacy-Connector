package legacyconnector.v1_6_4.net.minecraft.network.packet;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;

/** 1.6.4's enchant-item packet (client to server): the window and the enchanting table row the player picked (a container button). */
public class Packet108EnchantItem extends Packet {
    public int windowId;
    public int enchantment;

    public Packet108EnchantItem() {}

    public Packet108EnchantItem(int windowId, int enchantment) {
        this.windowId = windowId;
        this.enchantment = enchantment;
    }

    @Override
    public void readPacketData(DataInput in) throws IOException {
        windowId = in.readByte();
        enchantment = in.readByte();
    }

    @Override
    public void writePacketData(DataOutput out) throws IOException {
        out.writeByte(windowId);
        out.writeByte(enchantment);
    }

    @Override
    public int getPacketSize() {
        return 2;
    }
}
