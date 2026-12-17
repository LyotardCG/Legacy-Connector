package legacyconnector.v1_20_1.net.minecraftforge.network;

import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;

/**
 * Forge's per-channel record behind a {@code SimpleChannel}. Mods reach it only through {@code NetworkRegistry.findTarget} (GeckoLib 3 reuses an existing
 * channel that way and creates its own when there is none) and {@code new SimpleChannel(instance)}.
 */
public class NetworkInstance {
    private final ResourceLocation channelName;
    private final Supplier<String> networkProtocolVersion;
    private final Predicate<String> clientAcceptedVersions;
    private final Predicate<String> serverAcceptedVersions;

    public NetworkInstance(ResourceLocation channelName, Supplier<String> networkProtocolVersion, Predicate<String> clientAcceptedVersions,
            Predicate<String> serverAcceptedVersions) {
        this.channelName = channelName;
        this.networkProtocolVersion = networkProtocolVersion;
        this.clientAcceptedVersions = clientAcceptedVersions;
        this.serverAcceptedVersions = serverAcceptedVersions;
    }

    public ResourceLocation getChannelName() {
        return channelName;
    }

    public Supplier<String> networkProtocolVersion() {
        return networkProtocolVersion;
    }

    public Predicate<String> clientAcceptedVersions() {
        return clientAcceptedVersions;
    }

    public Predicate<String> serverAcceptedVersions() {
        return serverAcceptedVersions;
    }
}
