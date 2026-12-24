package legacyconnector.v1_20_1.net.minecraftforge.network;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Forge's login handshake handler (36-47): login messages of a {@code SimpleChannel} are handed to consumers built with {@link #indexFirst} or
 * {@link #biConsumerFor}, which receive the handler of the connection. {@code indexFirst} first acknowledges the message's login index
 * ({@link #handleIndexedMessage}): on the server that ends the wait for the client's answer to the payload with that index ({@link LoginExchange}).
 */
public class HandshakeHandler {
    /** Forge's handshake log marker and logger (mods that add login messages log with them). */
    public static final org.apache.logging.log4j.Marker FMLHSMARKER = org.apache.logging.log4j.MarkerManager.getMarker("FMLHANDSHAKE").setParents(NetworkConstants.NETWORK);
    public static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger(HandshakeHandler.class);
    private static final HandshakeHandler DETACHED = new HandshakeHandler();

    private final net.minecraft.network.Connection connection;

    /** A handler of no connection: its acknowledgements reach nothing (code built against the earlier stand-in links). */
    public HandshakeHandler() {
        this(null);
    }

    private HandshakeHandler(net.minecraft.network.Connection connection) {
        this.connection = connection;
    }

    /** The handler of the connection a message came from (one without a context, as in tests, has none). */
    static HandshakeHandler of(Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context c = context == null ? null : context.get();
        net.minecraft.network.Connection connection = c == null ? null : c.getNetworkManager();
        return connection == null ? DETACHED : new HandshakeHandler(connection);
    }

    public static <MSG extends java.util.function.IntSupplier> BiConsumer<MSG, Supplier<NetworkEvent.Context>> biConsumerFor(HandshakeHandler$HandshakeConsumer<MSG> consumer) {
        return (message, context) -> consumer.accept(of(context), message, context);
    }

    /** Forge's form: the message's login index is acknowledged, then {@code next} runs. */
    public static <MSG extends java.util.function.IntSupplier> BiConsumer<MSG, Supplier<NetworkEvent.Context>> indexFirst(HandshakeHandler$HandshakeConsumer<MSG> next) {
        return biConsumerFor((HandshakeHandler handler, MSG message, Supplier<NetworkEvent.Context> context) -> {
            handler.handleIndexedMessage(message, context);
            next.accept(handler, message, context);
        });
    }

    /** The answer with the message's login index has come. */
    public <MSG extends java.util.function.IntSupplier> void handleIndexedMessage(MSG message, Supplier<NetworkEvent.Context> context) {
        if (connection != null) LoginExchange.acknowledge(connection, message.getAsInt());
    }

    /** Whether the connection is a vanilla (non-modded) one: never, the loader runs on NeoForge. */
    public boolean isVanilla() {
        return false;
    }
}
