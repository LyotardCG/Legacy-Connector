package legacyconnector.v1_12_2.net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import java.util.zip.Deflater;

/** 1.12.2's writer of compressed packets (see {@link NettyCompressionDecoder}): packets below the threshold go out as they are, marked with a 0. */
public class NettyCompressionEncoder extends MessageToByteEncoder<ByteBuf> {
    private final byte[] chunk = new byte[8192];
    private final Deflater deflater = new Deflater();
    private int threshold;

    public NettyCompressionEncoder(int threshold) {
        this.threshold = threshold;
    }

    @Override
    protected void encode(ChannelHandlerContext context, ByteBuf in, ByteBuf out) throws Exception {
        int size = in.readableBytes();
        PacketBuffer buffer = new PacketBuffer(out);
        if (size < threshold) {
            buffer.writeVarInt(0);
            buffer.writeBytes(in);
            return;
        }
        byte[] data = new byte[size];
        in.readBytes(data);
        buffer.writeVarInt(size);
        deflater.setInput(data, 0, size);
        deflater.finish();
        while (!deflater.finished()) buffer.writeBytes(chunk, 0, deflater.deflate(chunk));
        deflater.reset();
    }

    public void setCompressionThreshold(int threshold) {
        this.threshold = threshold;
    }
}
