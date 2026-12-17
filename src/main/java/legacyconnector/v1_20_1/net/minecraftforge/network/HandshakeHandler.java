package legacyconnector.v1_20_1.net.minecraftforge.network;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Forge 1.20.1's login handshake handler: login-phase messages of a {@code SimpleChannel} are handed to consumers built with {@link #indexFirst} or
 * {@link #biConsumerFor}, which receive the handler of the connection. The messages travel in NeoForge's configuration phase here
 * ({@code SimpleChannel.registerLoginTasks}); the consumers get one shared handler (Forge's per-connection state, the pending reply indices, is not kept:
 * every answer is accepted).
 */
public class HandshakeHandler {
    private static final HandshakeHandler SHARED = new HandshakeHandler();

    public static <MSG extends java.util.function.IntSupplier> BiConsumer<MSG, Supplier<NetworkEvent.Context>> biConsumerFor(HandshakeHandler$HandshakeConsumer<MSG> consumer) {
        return (message, context) -> consumer.accept(SHARED, message, context);
    }

    public static <MSG extends java.util.function.IntSupplier> BiConsumer<MSG, Supplier<NetworkEvent.Context>> indexFirst(HandshakeHandler$HandshakeConsumer<MSG> next) {
        return biConsumerFor(next);
    }

    /** Whether the connection is a vanilla (non-modded) one: never, the loader runs on NeoForge. */
    public boolean isVanilla() {
        return false;
    }
}
