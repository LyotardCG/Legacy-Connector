package legacyconnector.v1_12_2.net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import java.io.IOException;
import java.util.List;

/**
 * 1.12.2's decoder of a channel's pipeline: packet id, then the packet's data, for the state in the channel's {@link NetworkManager#PROTOCOL_ATTRIBUTE_KEY}.
 * It reads the ids legacy code registered in {@link EnumConnectionState}; the game's own connection has a modern decoder.
 */
public class NettyPacketDecoder extends ByteToMessageDecoder {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Network");
    private final EnumPacketDirection direction;

    public NettyPacketDecoder(EnumPacketDirection direction) {
        this.direction = direction;
    }

    @Override
    protected void decode(ChannelHandlerContext context, ByteBuf in, List<Object> out) throws Exception {
        if (in.readableBytes() == 0) return;
        PacketBuffer buffer = new PacketBuffer(in);
        int id = buffer.readVarInt();
        EnumConnectionState state = context.channel().attr(NetworkManager.PROTOCOL_ATTRIBUTE_KEY).get();
        Packet<?> packet = state.getPacket(direction, id);
        if (packet == null) throw new IOException("Bad packet id " + id);
        packet.readPacketData(buffer);
        if (buffer.readableBytes() > 0) {
            throw new IOException("Packet " + state.getId() + "/" + id + " (" + packet.getClass().getSimpleName() + ") was larger than I expected, found "
                    + buffer.readableBytes() + " bytes extra whilst reading packet " + id);
        }
        out.add(packet);
        if (LOGGER.isDebugEnabled()) LOGGER.debug(" IN: [{}:{}] {}", state, id, packet.getClass().getName());
    }
}
