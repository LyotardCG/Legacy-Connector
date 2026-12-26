package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.handshake;

import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLOutboundHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;

/**
 * FML per-connection dispatcher. The layer has no FML handshake; a dispatcher stands for the connection a packet arrived on: its
 * handler, and {@link #sendProxy} sends a payload back over it (to that player, or to the server from a client).
 */
public class NetworkDispatcher {
    public static final io.netty.util.AttributeKey<NetworkDispatcher> FML_DISPATCHER = io.netty.util.AttributeKey.valueOf("fml:dispatcher");

    /** The connection it was made for, null for one the layer made for a handler. */
    public final legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager;
    private final INetHandler netHandler;
    private final Side side;

    /** 1.8 to 1.12: the client end of a connection, for connections a mod makes up. It has no handler before the handshake, which the game does itself here. */
    public NetworkDispatcher(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager) {
        this.manager = manager;
        this.netHandler = null;
        this.side = Side.CLIENT;
    }

    public NetworkDispatcher(INetHandler netHandler, Side side) {
        this(null, netHandler, side);
    }

    private NetworkDispatcher(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager, INetHandler netHandler, Side side) {
        this.manager = manager;
        this.netHandler = netHandler;
        this.side = side;
    }

    /** What the other end is: with this layer (FML's handshake completed), or without. */
    public enum ConnectionType {
        MODDED,
        /** A server without FML that registered channels; the layer cannot tell it from {@link #VANILLA}. */
        BUKKIT,
        VANILLA
    }

    /** The dispatcher of a connection, made at the first question once the connection plays; null before (FML set it when the connection opened). */
    public static NetworkDispatcher get(legacyconnector.v1_12_2.net.minecraft.network.NetworkManager manager) {
        var channel = manager.channel();
        if (channel == null) return null;
        var attribute = channel.attr(FML_DISPATCHER);
        NetworkDispatcher known = attribute.get();
        if (known != null) return known;
        INetHandler handler = manager.getNetHandler();
        if (handler == null) return null;
        NetworkDispatcher made = new NetworkDispatcher(manager, handler,
                manager.getDirection() == legacyconnector.v1_12_2.net.minecraft.network.EnumPacketDirection.SERVERBOUND ? Side.SERVER : Side.CLIENT);
        attribute.set(made);
        return made;
    }

    /** MODDED when the other end can take the layer's mod packets; null when the connection is not known. */
    public ConnectionType getConnectionType() {
        if (manager == null) return null;
        return manager.mcc$modern().getPacketListener() instanceof net.minecraftforge.common.extensions.ICommonPacketListener listener
                && listener.hasChannel(org.kylebeep.legacyconnector.core.network.LegacyPayload.TYPE) ? ConnectionType.MODDED : ConnectionType.VANILLA;
    }

    public INetHandler getNetHandler() {
        return netHandler;
    }

    public void sendProxy(FMLProxyPacket packet) {
        if (packet == null) return;
        if (netHandler == null) { // a connection a mod made up
            packet.setTarget(Side.SERVER); // this end is the client's, whatever the packet was made for
            manager.sendPacket(packet);
            return;
        }
        if (side == Side.SERVER && netHandler instanceof legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer h) {
            org.kylebeep.legacyconnector.v1_12_2.bridge.FmlChannelBridge1122.send(packet, FMLOutboundHandler.OutboundTarget.PLAYER, h.player);
        } else {
            packet.setTarget(Side.SERVER);
            org.kylebeep.legacyconnector.v1_12_2.bridge.FmlChannelBridge1122.send(packet, FMLOutboundHandler.OutboundTarget.TOSERVER, null);
        }
    }
}
