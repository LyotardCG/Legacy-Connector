package org.kylebeep.legacyconnector.v1_20_1.migrate;

import io.netty.channel.ChannelFuture;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;

/** What 1.18.2 to 1.20.1 handed to {@code Connection.doSendPacket} beside the packet, for the hooks of legacy mods. */
public final class SentPackets1201 {
    private SentPackets1201() {}

    /**
     * The protocol a packet belongs to ({@code ConnectionProtocol.getProtocolForPacket}): since 1.20.2 the packets of a protocol share its package. A mod's
     * own packet travels in a custom payload, which 1.20.1 only had while playing.
     */
    public static ConnectionProtocol protocol(Packet<?> packet) {
        String name = packet.getClass().getName();
        if (name.startsWith("net.minecraft.network.protocol.login.")) return ConnectionProtocol.LOGIN;
        if (name.startsWith("net.minecraft.network.protocol.status.") || name.startsWith("net.minecraft.network.protocol.ping.")) return ConnectionProtocol.STATUS;
        if (name.startsWith("net.minecraft.network.protocol.handshake.")) return ConnectionProtocol.HANDSHAKING;
        if (name.startsWith("net.minecraft.network.protocol.configuration.")) return ConnectionProtocol.CONFIGURATION;
        return ConnectionProtocol.PLAY;
    }

    /** 1.18.2's netty listener of a sent packet: tells 1.21.1's listener how it went. */
    public static GenericFutureListener<? extends Future<? super Void>> futureListener(PacketSendListener listener) {
        if (listener == null) return null;
        return (Future<? super Void> future) -> {
            if (future.isSuccess()) {
                listener.onSuccess();
                return;
            }
            Packet<?> instead = listener.onFailure(); // Connection.doSendPacket sends the packet a failed one is answered with
            if (instead != null && future instanceof ChannelFuture sent) sent.channel().writeAndFlush(instead);
        };
    }
}
