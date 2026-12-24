package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.forward.Packets164;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;
import org.junit.jupiter.api.Test;

/** A registered packet class is read on the sides it was registered for, and a tiny packet only for a mod with a handler and with the data it names. */
class PacketSides164Test {
    static int made;

    public static class Counted extends Packet {
        int value;

        public Counted() {
            made++;
        }

        public void readPacketData(DataInput in) throws IOException {
            value = in.readInt();
        }
    }

    public static class ToClient extends Counted {}

    public static class ToServer extends Counted {}

    public static class Both extends Counted {}

    private static DataInputStream wire(int id) {
        return new DataInputStream(new ByteArrayInputStream(new byte[] {(byte) id, 0, 0, 0, 7}));
    }

    @Test
    void aPacketIsReadOnItsOwnSideOnly() throws IOException {
        Packets164.addIdClassMapping(241, true, false, ToClient.class);
        Packets164.addIdClassMapping(242, false, true, ToServer.class);
        Packets164.addIdClassMapping(243, true, true, Both.class);
        assertInstanceOf(ToClient.class, Packets164.readPacket(null, wire(241), false, null));
        assertInstanceOf(ToServer.class, Packets164.readPacket(null, wire(242), true, null));
        assertInstanceOf(Both.class, Packets164.readPacket(null, wire(243), true, null));
        assertInstanceOf(Both.class, Packets164.readPacket(null, wire(243), false, null));
        int before = made;
        assertThrows(IOException.class, () -> Packets164.readPacket(null, wire(241), true, null));
        assertThrows(IOException.class, () -> Packets164.readPacket(null, wire(242), false, null));
        assertEquals(before, made, "refused before the packet is made");
    }

    private static byte[] tiny(String mod, int length, byte... data) throws IOException {
        var bytes = new ByteArrayOutputStream();
        var out = new DataOutputStream(bytes);
        out.writeUTF(mod);
        out.writeShort(5);
        out.writeInt(length);
        out.write(data);
        return bytes.toByteArray();
    }

    @Test
    void aTinyPacketReachesItsHandlerWithItsData() throws IOException {
        List<byte[]> got = new ArrayList<>();
        Network164.registerTinyHandler("tinytest", (handler, packet) -> got.add(packet.itemData));
        Network164.receiveTiny("t", tiny("tinytest", 3, (byte) 1, (byte) 2, (byte) 3), Side.SERVER, null);
        Network164.receiveTiny("t", tiny("tinytest", 40000, new byte[40000]), Side.CLIENT, null);
        assertEquals(2, got.size());
        assertArrayEquals(new byte[] {1, 2, 3}, got.get(0));
        // lengths the packet does not hold: no array of that size is made
        for (int length : new int[] {-1, 4, Integer.MAX_VALUE}) Network164.receiveTiny("t", tiny("tinytest", length, (byte) 1, (byte) 2, (byte) 3), Side.SERVER, null);
        Network164.receiveTiny("t", tiny("nobody", Integer.MAX_VALUE), Side.SERVER, null);
        assertEquals(2, got.size());
    }
}
