package legacyconnector.v1_12_2.net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.zip.Inflater;

/**
 * 1.12.2's reader of compressed packets for a pipeline a mod builds itself (the game's own connection has its own): the unpacked length, 0 for a packet
 * that was too small to be packed, then the data.
 */
public class NettyCompressionDecoder extends ByteToMessageDecoder {
    private static final int LARGEST = 2097152;
    private final Inflater inflater = new Inflater();
    private int threshold;

    public NettyCompressionDecoder(int threshold) {
        this.threshold = threshold;
    }

    @Override
    protected void decode(ChannelHandlerContext context, ByteBuf in, List<Object> out) throws Exception {
        if (in.readableBytes() == 0) return;
        PacketBuffer buffer = new PacketBuffer(in);
        int size = buffer.readVarInt();
        if (size == 0) {
            out.add(buffer.readBytes(buffer.readableBytes()));
            return;
        }
        if (size < threshold) throw new DecoderException("Badly compressed packet - size of " + size + " is below server threshold of " + threshold);
        if (size > LARGEST) throw new DecoderException("Badly compressed packet - size of " + size + " is larger than protocol maximum of " + LARGEST);
        byte[] packed = new byte[buffer.readableBytes()];
        buffer.readBytes(packed);
        inflater.setInput(packed);
        byte[] data = new byte[size];
        inflater.inflate(data);
        out.add(Unpooled.wrappedBuffer(data));
        inflater.reset();
    }

    public void setCompressionThreshold(int threshold) {
        this.threshold = threshold;
    }
}
