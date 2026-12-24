package legacyconnector.v1_6_4.net.minecraft.network;

import java.util.AbstractList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.network.NetHandlerPlayServer;
import legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer;
import legacyconnector.v1_7_10.net.minecraft.server.management.ServerConfigurationManager;

/**
 * 1.6.4's {@code NetworkListenThread} ({@code server.getNetworkThread()}): the server's list of player connection handlers, gone in 1.7.10 (the host's
 * network system ticks the connections). Mods built on the 1.6.4 Player API swap a player's handler for their own subclass by reflection:
 * find the {@code NetServerHandler} of the player in {@code connections}, build theirs, {@code connections.set(i, theirs)}. Here {@code connections}
 * is a live view over the online players' legacy handlers ({@code EntityPlayerMP.playerNetServerHandler}); setting an element makes the new
 * handler that player's handler. The host still receives the packets: a replaced handler's own packet methods are not called by the game's network.
 */
public class NetworkListenThread {
    /** 1.6.4 field order: connections, isListening, mcServer. */
    private final List<NetHandlerPlayServer> connections;
    private volatile boolean isListening = true;
    private final MinecraftServer mcServer;

    public NetworkListenThread(MinecraftServer server) {
        this.mcServer = server;
        this.connections = new Handlers(server);
    }

    public MinecraftServer getServer() {
        return mcServer;
    }

    /** 1.6.4 {@code addPlayer}: a handler the mod made for a player becomes that player's handler. */
    public void addPlayer(NetHandlerPlayServer handler) {
        if (handler != null && handler.playerEntity != null) EntityPlayerMP.mcc$set$playerNetServerHandler(handler.playerEntity, handler);
    }

    /** 1.6.4 {@code stopListening}: the host owns the sockets. */
    public void stopListening() {
        isListening = false;
    }

    /** 1.6.4 {@code networkTick}: the host ticks every connection. */
    public void networkTick() {
    }

    private static final class Handlers extends AbstractList<NetHandlerPlayServer> {
        private final MinecraftServer server;

        Handlers(MinecraftServer server) {
            this.server = server;
        }

        private List<?> players() {
            ServerConfigurationManager manager = server == null ? null : server.getConfigurationManager();
            return manager == null ? List.of() : ServerConfigurationManager.mcc$get$playerEntityList(manager);
        }

        @Override
        public NetHandlerPlayServer get(int index) {
            return EntityPlayerMP.mcc$get$playerNetServerHandler((EntityPlayerMP) players().get(index));
        }

        @Override
        public int size() {
            return players().size();
        }

        /** The handler at {@code index} becomes the handler of the player it serves (the mod built it for that player). */
        @Override
        public NetHandlerPlayServer set(int index, NetHandlerPlayServer handler) {
            EntityPlayerMP player = (EntityPlayerMP) players().get(index);
            NetHandlerPlayServer before = EntityPlayerMP.mcc$get$playerNetServerHandler(player);
            EntityPlayerMP.mcc$set$playerNetServerHandler(handler.playerEntity != null ? handler.playerEntity : player, handler);
            return before;
        }
    }
}
