package legacyconnector.v1_6_4.net.minecraft.network;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import legacyconnector.v1_7_10.net.minecraft.network.INetHandler;
import legacyconnector.v1_7_10.net.minecraft.network.NetworkManager;
import org.kylebeep.legacyconnector.v1_6_4.bridge.Manager164;

/** 1.6.4's connection over the network. */
public class TcpConnection extends Manager164 {
    private Socket networkSocket;

    public TcpConnection(NetworkManager connection, INetHandler handler) {
        super(connection, handler);
    }

    /** The connection's socket, null once it is closed (as after the original's shutdown). See {@link Netty}. */
    public Socket getSocket() {
        NetworkManager connection = mcc$connection();
        if (connection == null || !connection.isChannelOpen()) return null;
        if (networkSocket == null) networkSocket = new Netty(connection);
        return networkSocket;
    }

    /**
     * The game's connection is a Netty channel, which gives no socket away. This one answers what mods ask of it (who is at the other end, whether it is
     * open) and closes the connection; its streams stay closed, because reading or writing beside the channel would break the connection.
     */
    private static final class Netty extends Socket {
        private final NetworkManager connection;

        Netty(NetworkManager connection) {
            this.connection = connection;
        }

        @Override
        public SocketAddress getRemoteSocketAddress() {
            return connection.getSocketAddress();
        }

        @Override
        public InetAddress getInetAddress() {
            return getRemoteSocketAddress() instanceof InetSocketAddress a ? a.getAddress() : null;
        }

        @Override
        public int getPort() {
            return getRemoteSocketAddress() instanceof InetSocketAddress a ? a.getPort() : 0;
        }

        @Override
        public SocketAddress getLocalSocketAddress() {
            return connection.channel() == null ? null : connection.channel().localAddress();
        }

        @Override
        public InetAddress getLocalAddress() {
            return getLocalSocketAddress() instanceof InetSocketAddress a ? a.getAddress() : null;
        }

        @Override
        public int getLocalPort() {
            return getLocalSocketAddress() instanceof InetSocketAddress a ? a.getPort() : -1;
        }

        @Override
        public boolean isConnected() {
            return true;
        }

        @Override
        public boolean isBound() {
            return true;
        }

        @Override
        public boolean isClosed() {
            return !connection.isChannelOpen();
        }

        @Override
        public synchronized void close() {
            connection.closeChannel(null);
        }

        @Override
        public String toString() {
            return "Socket[addr=" + getInetAddress() + ",port=" + getPort() + ",localport=" + getLocalPort() + "]";
        }
    }
}
