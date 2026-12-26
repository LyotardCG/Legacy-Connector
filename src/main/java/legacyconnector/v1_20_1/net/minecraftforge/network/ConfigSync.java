package legacyconnector.v1_20_1.net.minecraftforge.network;

import java.util.List;
import java.util.function.Supplier;
import org.apache.commons.lang3.tuple.Pair;

/** Forge 36-47's {@code ConfigSync} singleton over NeoForge's static one: server config files as handshake messages, and their use on the client. */
public class ConfigSync {
    public static final ConfigSync INSTANCE = new ConfigSync();

    private ConfigSync() {
    }

    /** The server configs as login messages; a local client shares the server's files and gets none. */
    public List<Pair<String, HandshakeMessages$S2CConfigData>> syncConfigs(boolean isLocal) {
        if (isLocal) return List.of();
        return net.neoforged.neoforge.network.ConfigSync.syncConfigs().stream()
                .map(p -> Pair.of("Config " + p.fileName(), new HandshakeMessages$S2CConfigData(p.fileName(), p.contents()))).toList();
    }

    public void receiveSyncedConfig(final HandshakeMessages$S2CConfigData message, final Supplier<NetworkEvent.Context> context) {
        net.neoforged.neoforge.network.ConfigSync.receiveSyncedConfig(message.getBytes(), message.getFileName());
    }
}
