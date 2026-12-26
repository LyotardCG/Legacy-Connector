package legacyconnector.v1_12_2.net.minecraft.network;

import legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer;

/** The ports the server listens on: a view of the game's own listener, so a port a mod opens (a LAN port of its choice) is a real one. */
public class NetworkSystem {
    private final MinecraftServer server;
    private final net.minecraft.server.MinecraftServer mcc$server;
    /** Phantom: whether the listener runs; redirected to {@link #mcc$get$isAlive}. */
    @Deprecated
    public volatile boolean isAlive;

    /** The system of a running server. */
    public NetworkSystem(MinecraftServer server, net.minecraft.server.MinecraftServer modern) {
        this.server = server;
        this.mcc$server = modern;
    }

    public net.minecraft.server.MinecraftServer mcc$server() {
        return mcc$server;
    }

    public static boolean mcc$get$isAlive(NetworkSystem s) {
        return s.mcc$server.getConnection().running;
    }

    public static void mcc$set$isAlive(NetworkSystem s, boolean alive) {
        s.mcc$server.getConnection().running = alive;
    }

    /** Listens on another address and port. */
    public void addEndpoint(java.net.InetAddress address, int port) throws java.io.IOException {
        if (address instanceof java.net.Inet6Address) System.setProperty("java.net.preferIPv4Stack", "false");
        mcc$server.getConnection().startTcpServerListener(address, port);
    }

    /** Opens a port inside this process and tells its address. */
    public java.net.SocketAddress addLocalEndpoint() {
        return mcc$server.getConnection().startMemoryChannel();
    }

    /** Closes all ports. */
    public void terminateEndpoints() {
        mcc$server.getConnection().stop();
    }

    /** Works through what the connections have received. */
    public void networkTick() {
        mcc$server.getConnection().tick();
    }

    public MinecraftServer getServer() {
        return server;
    }
}
