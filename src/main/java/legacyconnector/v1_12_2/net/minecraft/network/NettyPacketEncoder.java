package legacyconnector.v1_12_2.net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import java.io.IOException;

/** 1.12.2's encoder of a channel's pipeline: the packet's id in the channel's connection state, then its data (see {@link NettyPacketDecoder}). */
public class NettyPacketEncoder extends MessageToByteEncoder<Packet<?>> {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Network");
    private final EnumPacketDirection direction;

    public NettyPacketEncoder(EnumPacketDirection direction) {
        this.direction = direction;
    }

    @Override
    protected void encode(ChannelHandlerContext context, Packet<?> packet, ByteBuf out) throws Exception {
        EnumConnectionState state = context.channel().attr(NetworkManager.PROTOCOL_ATTRIBUTE_KEY).get();
        if (state == null) throw new RuntimeException("ConnectionProtocol unknown: " + packet);
        Integer id = state.getPacketId(direction, packet);
        if (LOGGER.isDebugEnabled()) LOGGER.debug("OUT: [{}:{}] {}", state, id, packet.getClass().getName());
        if (id == null) throw new IOException("Can't serialize unregistered packet");
        PacketBuffer buffer = new PacketBuffer(out);
        buffer.writeVarInt(id);
        packet.writePacketData(buffer);
    }
}
