package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.multiplayer.ClientPacketListener;

/** Commands a mod sends over the client's connection (1.19.3 to 1.20.1 called these methods themselves). */
public final class SentCommands1201 {
    private SentCommands1201() {}

    public static void sendCommand(ClientPacketListener connection, String command) {
        connection.sendCommand(GiveLines1201.now(command));
    }

    public static boolean sendUnsignedCommand(ClientPacketListener connection, String command) {
        return connection.sendUnsignedCommand(GiveLines1201.now(command));
    }
}
