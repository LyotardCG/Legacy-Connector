package legacyconnector.v1_20_1.net.minecraftforge.network;

import java.util.function.Supplier;

/**
 * {@code HandshakeHandler.HandshakeConsumer}: what a login message consumer looks like (see {@link HandshakeHandler}). Forge bounds the message by
 * {@code IntSupplier} (its reply index), so a mod's lambda implements {@code accept(HandshakeHandler, IntSupplier, Supplier)}: the bound keeps that erasure.
 */
@FunctionalInterface
public interface HandshakeHandler$HandshakeConsumer<MSG extends java.util.function.IntSupplier> {
    void accept(HandshakeHandler handler, MSG message, Supplier<NetworkEvent.Context> context);

    /** The shape this stand-in had before the bound (code translated against it still links). */
    @SuppressWarnings("unchecked")
    default void accept(HandshakeHandler handler, Object message, Supplier<NetworkEvent.Context> context) {
        accept(handler, (MSG) message, context);
    }
}
