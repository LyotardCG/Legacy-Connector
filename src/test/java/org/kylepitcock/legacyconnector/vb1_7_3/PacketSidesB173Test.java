package org.kylepitcock.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.vb1_7_3.net.minecraft.network.packet.Packet;
import org.junit.jupiter.api.Test;

/** The server makes only the packets registered as ones it reads. */
class PacketSidesB173Test {
    static int made;

    public static class ToClient extends Packet {
        public ToClient() {
            made++;
        }
    }

    public static class ToServer extends Packet {}

    @Test
    void theServerMakesItsOwnPacketsOnly() {
        Packet.register(191, true, false, ToClient.class);
        Packet.register(192, false, true, ToServer.class);
        assertInstanceOf(ToServer.class, PacketsB173.serverPacket(192));
        assertNull(PacketsB173.serverPacket(191));
        assertNull(PacketsB173.serverPacket(193));
        assertEquals(0, made);
        assertInstanceOf(ToClient.class, Packet.create(191), "a mod may still make it by id");
    }
}
