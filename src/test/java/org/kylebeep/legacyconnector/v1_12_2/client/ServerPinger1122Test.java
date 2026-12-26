package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.UnknownHostException;
import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData;
import legacyconnector.v1_12_2.net.minecraft.client.network.ServerPinger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A server that cannot be reached: the pinger tells the caller, whose words stay in the entry. */
class ServerPinger1122Test {
    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    @Test void aFailureIsThrownAndNotOverwritten() throws Exception {
        int closed;
        try (var socket = new java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            closed = socket.getLocalPort();
        }
        stays("127.0.0.1:" + closed, java.io.IOException.class);
        stays("nowhere.invalid:1", UnknownHostException.class);
    }

    private static void stays(String address, Class<? extends Exception> why) {
        var pinger = new ServerPinger();
        var server = new ServerData("name", address, false);
        assertThrows(why, () -> pinger.ping(server));
        server.pinged = true;
        server.serverMOTD = "why";
        pinger.pingPendingNetworks();
        assertEquals("why", server.serverMOTD);
    }
}
