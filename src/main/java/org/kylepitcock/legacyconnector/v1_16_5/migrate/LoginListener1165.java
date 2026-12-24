package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketListener;

/**
 * Forge 36 delivered login payloads ({@code NetworkEvent.LoginPayloadEvent}) while the connection was still logging in, so a handler that asked
 * {@code context.getNetworkManager().getPacketListener()} got the login listener, and handlers test for it ({@code instanceof ClientLoginNetHandler}) before
 * they act. Since 1.20.2 those payloads travel in the configuration phase, after the login listener has handed the connection to the configuration listener.
 * <p>
 * Legacy calls of {@code Connection.getPacketListener()} come here ({@code forward/1.16.5/mc-calls.tsv}). While a login payload is being dispatched on a
 * connection in the configuration phase, they answer the login listener that connection had, as Forge 36 did; at every other time the connection's own
 * listener. The client remembers its login listener when the login ends ({@code ClientHandshakeLoginListener1165Mixin}); only the latest one is kept (a
 * client has one connection to a server at a time).
 */
public final class LoginListener1165 {
    private static final ThreadLocal<Connection> DISPATCHING = new ThreadLocal<>();
    private static volatile Connection lastConnection;
    private static volatile PacketListener lastLoginListener;

    private LoginListener1165() {}

    /** The client's login listener of {@code connection}, which hands the connection to the configuration phase now. */
    public static void loggedIn(Connection connection, PacketListener loginListener) {
        lastLoginListener = loginListener;
        lastConnection = connection;
    }

    /** Runs the dispatch of a login payload received on {@code connection}. */
    public static void dispatching(Connection connection, Runnable dispatch) {
        Connection outer = DISPATCHING.get();
        DISPATCHING.set(connection);
        try {
            dispatch.run();
        } finally {
            if (outer == null) DISPATCHING.remove();
            else DISPATCHING.set(outer);
        }
    }

    /** Legacy {@code Connection.getPacketListener()}. */
    public static PacketListener getPacketListener(Connection connection) {
        PacketListener now = connection.getPacketListener();
        if (connection != DISPATCHING.get() || now == null || now.protocol() != ConnectionProtocol.CONFIGURATION) return now;
        PacketListener login = lastConnection == connection ? lastLoginListener : null;
        return login != null ? login : now;
    }
}
