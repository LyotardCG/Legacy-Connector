package org.kylepitcock.legacyconnector.core.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import org.kylepitcock.legacyconnector.forge.compat.network.IPayloadContext;
import org.kylepitcock.legacyconnector.forge.compat.network.Payloads;
import org.slf4j.LoggerFactory;

/** Routes {@link LegacyPayload}s to the legacy family that owns the channel. */
public final class LegacyNetwork {
    private static final Map<String, BiConsumer<LegacyPayload, IPayloadContext>> RECEIVERS = new ConcurrentHashMap<>();

    private LegacyNetwork() {}

    public static void registerReceiver(String version, BiConsumer<LegacyPayload, IPayloadContext> receiver) {
        var previous = RECEIVERS.put(version, receiver);
        // one receiver per family: a second one silently takes over the first one's packets
        if (previous != null && previous != receiver)
            LoggerFactory.getLogger("LegacyConnector/network").error("Two receivers registered for legacy payload family {}; the earlier one no longer gets its packets", version);
    }

    private static boolean registered;

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        Payloads.register(LegacyPayload.class, LegacyPayload::write, LegacyPayload::read, LegacyNetwork::receive);
    }

    private static void receive(LegacyPayload payload, IPayloadContext context) {
        var receiver = RECEIVERS.get(payload.version());
        if (receiver == null) {
            LoggerFactory.getLogger("LegacyConnector/Network").debug("Dropping legacy message for unknown family {}", PeerNames.shown(payload.version()));
            return;
        }
        receiver.accept(payload, context);
    }
}
