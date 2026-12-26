package legacyconnector.v1_12_2.net.minecraft.client.network;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Finds worlds opened to the local network: they announce themselves on a multicast address, which the modern game still does the same way. */
public class LanServerDetector {
    private static final AtomicInteger THREADS = new AtomicInteger();
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Client");

    /** The worlds found so far. Filled by the search thread and read by the screen. */
    public static class LanServerList {
        private final List<LanServerInfo> listOfLanServers = new ArrayList<>();
        boolean wasUpdated;

        public synchronized boolean getWasUpdated() {
            return wasUpdated;
        }

        public synchronized void setWasNotUpdated() {
            wasUpdated = false;
        }

        /** 1.12 gave a view of the list the search thread goes on writing to; a copy cannot fail under the screen that walks it. */
        public synchronized List<LanServerInfo> getLanServers() {
            return Collections.unmodifiableList(new ArrayList<>(listOfLanServers));
        }

        /** An announcement ({@code [MOTD]name[/MOTD][AD]port[/AD]}) that came from that address. */
        public synchronized void addServer(String pingResponse, InetAddress ipAddress) {
            String port = net.minecraft.client.server.LanServerPinger.parseAddress(pingResponse);
            if (port == null) return;
            String address = ipAddress.getHostAddress() + ":" + port;
            for (LanServerInfo known : listOfLanServers) {
                if (known.getServerIpPort().equals(address)) {
                    known.updateLastSeen();
                    return;
                }
            }
            listOfLanServers.add(new LanServerInfo(net.minecraft.client.server.LanServerPinger.parseMotd(pingResponse), address));
            wasUpdated = true;
        }
    }

    /** Listens for the announcements until interrupted. */
    public static class ThreadLanServerFind extends Thread {
        private final LanServerList localServerList;
        private final InetAddress broadcastAddress;
        private final MulticastSocket socket;

        @SuppressWarnings("deprecation") // joinGroup(InetAddress): every interface choice is left to the system, as it was
        public ThreadLanServerFind(LanServerList list) throws IOException {
            super("LanServerDetector #" + THREADS.incrementAndGet());
            this.localServerList = list;
            setDaemon(true);
            this.socket = new MulticastSocket(4445);
            // 224.0.2.60, or the IPv6 group the modern game announces worlds on when the system prefers IPv6
            this.broadcastAddress = InetAddress.getByName(net.minecraft.client.server.LanServerPinger.MULTICAST_GROUP);
            socket.setSoTimeout(5000);
            socket.joinGroup(broadcastAddress);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void run() {
            byte[] buffer = new byte[1024];
            while (!isInterrupted()) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(packet);
                } catch (SocketTimeoutException quiet) {
                    continue;
                } catch (IOException e) {
                    LOGGER.error("Couldn't ping server", e);
                    break;
                }
                localServerList.addServer(new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8), packet.getAddress());
            }
            try {
                socket.leaveGroup(broadcastAddress);
            } catch (IOException ignored) {
                // closing it leaves the group too
            }
            socket.close();
        }
    }
}
