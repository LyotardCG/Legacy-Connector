package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network;

import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;
import legacyconnector.v1_12_2.net.minecraft.network.NetworkManager;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;

/** FML's network events: custom packets (posted on their {@link FMLEventChannel}'s bus) and connections (on the game bus). */
public class FMLNetworkEvent<T extends INetHandler> extends Event {
    private final T handler;
    private final NetworkManager manager;
    private final Class<T> type;

    FMLNetworkEvent(T thing, Class<T> type, NetworkManager manager) {
        this.handler = thing;
        this.type = type;
        this.manager = manager;
    }

    public T getHandler() {
        return handler;
    }

    public NetworkManager getManager() {
        return manager;
    }

    public Class<T> getHandlerType() {
        return type;
    }

    public static class ClientConnectedToServerEvent extends FMLNetworkEvent<INetHandler> {
        private final boolean isLocal;
        private final String connectionType;

        public ClientConnectedToServerEvent(NetworkManager manager, String connectionType) {
            super(legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.simpleimpl.MessageContext.clientHandler(), INetHandler.class, manager);
            this.isLocal = manager != null && manager.isLocalChannel();
            this.connectionType = connectionType;
        }

        public boolean isLocal() {
            return isLocal;
        }

        public String getConnectionType() {
            return connectionType;
        }
    }

    /**
     * The other end named channels it listens to ("REGISTER") or no longer does ("UNREGISTER"). FML sent its own list while connecting; the layer's
     * connections have no such list, so the event comes for the packets mods and server plugins send themselves.
     */
    public static class CustomPacketRegistrationEvent<S extends INetHandler> extends FMLNetworkEvent<S> {
        private final com.google.common.collect.ImmutableSet<String> registrations;
        private final String operation;
        private final Side side;

        public CustomPacketRegistrationEvent(NetworkManager manager, java.util.Set<String> registrations, String operation, Side side, Class<S> type) {
            super(type.cast(manager.getNetHandler()), type, manager);
            this.registrations = com.google.common.collect.ImmutableSet.copyOf(registrations);
            this.side = side;
            this.operation = operation;
        }

        public com.google.common.collect.ImmutableSet<String> getRegistrations() {
            return registrations;
        }

        public String getOperation() {
            return operation;
        }

        public Side getSide() {
            return side;
        }
    }

    public static class ServerConnectionFromClientEvent extends FMLNetworkEvent<INetHandler> {
        private final boolean isLocal;

        public ServerConnectionFromClientEvent(INetHandler handler, NetworkManager manager) {
            super(handler, INetHandler.class, manager);
            this.isLocal = manager != null && manager.isLocalChannel();
        }

        public boolean isLocal() {
            return isLocal;
        }
    }

    public static class ServerDisconnectionFromClientEvent extends FMLNetworkEvent<INetHandler> {
        public ServerDisconnectionFromClientEvent(INetHandler handler, NetworkManager manager) {
            super(handler, INetHandler.class, manager);
        }
    }

    public static class ClientDisconnectionFromServerEvent extends FMLNetworkEvent<INetHandler> {
        public ClientDisconnectionFromServerEvent(NetworkManager manager) {
            super(legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.simpleimpl.MessageContext.clientHandler(), INetHandler.class, manager);
        }
    }

    public static class CustomPacketEvent<S extends INetHandler> extends FMLNetworkEvent<S> {
        private final FMLProxyPacket packet;
        /** Set by a handler to answer the sender. */
        private FMLProxyPacket reply;

        CustomPacketEvent(S handler, Class<S> type, NetworkManager manager, FMLProxyPacket packet) {
            super(handler, type, manager);
            this.packet = packet;
        }

        public FMLProxyPacket getPacket() {
            return packet;
        }

        public FMLProxyPacket getReply() {
            return reply;
        }

        public void setReply(FMLProxyPacket reply) {
            this.reply = reply;
        }

        public Side side() {
            return packet.handler() instanceof legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer ? Side.SERVER : Side.CLIENT;
        }
    }

    public static class ClientCustomPacketEvent extends CustomPacketEvent<INetHandler> {
        public ClientCustomPacketEvent(NetworkManager manager, FMLProxyPacket packet) {
            super(legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.simpleimpl.MessageContext.clientHandler(), INetHandler.class, manager, packet);
        }
    }

    public static class ServerCustomPacketEvent extends CustomPacketEvent<INetHandler> {
        public ServerCustomPacketEvent(NetworkManager manager, FMLProxyPacket packet) {
            super(packet.handler(), INetHandler.class, manager, packet);
        }
    }
}
