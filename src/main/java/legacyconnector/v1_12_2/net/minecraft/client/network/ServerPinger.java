package legacyconnector.v1_12_2.net.minecraft.client.network;

import java.net.UnknownHostException;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData;

/**
 * Asks servers for their status (MOTD, player count, version, latency) through the game's pinger; what it knows is copied into the legacy
 * entry every tick until the server has answered in full. An address that is not found or a refused connection is the caller's to report, as in 1.12.2.
 */
public class ServerPinger {
    private final net.minecraft.client.multiplayer.ServerStatusPinger modern = new net.minecraft.client.multiplayer.ServerStatusPinger();
    private final Map<ServerData, net.minecraft.client.multiplayer.ServerData> pending = new java.util.concurrent.ConcurrentHashMap<>();

    public ServerPinger() {
    }

    public void ping(ServerData server) throws UnknownHostException {
        var data = server.mcc$modern();
        // the game's pinger only writes "can't connect" into its own entry for an unknown address, 1.12.2's threw
        if (net.minecraft.client.multiplayer.resolver.ServerNameResolver.DEFAULT
                .resolveAddress(net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(data.ip)).isEmpty()) throw new UnknownHostException(data.ip);
        pending.put(server, data);
        boolean asked = false;
        try {
            // Forge 1.20.1 writes -1 as the ping until the server answers, and calls back once for the state and the ping
            modern.pingServer(data, () -> server.mcc$update(data));
            asked = true;
        } finally {
            if (!asked) pending.remove(server); // the caller writes the reason into the entry: a later copy must not take it away
        }
    }

    /** Drives the pending pings (called every tick by the screen that pings) and copies what arrived. */
    public void pingPendingNetworks() {
        modern.tick();
        pending.forEach((legacy, data) -> {
            boolean done = data.ping >= 0L;
            legacy.mcc$update(data);
            if (done) pending.remove(legacy, data);
        });
    }

    public void clearPendingNetworks() {
        modern.removeAll();
        pending.clear();
    }
}
