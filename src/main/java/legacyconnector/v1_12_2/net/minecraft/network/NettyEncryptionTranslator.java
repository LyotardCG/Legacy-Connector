package legacyconnector.v1_12_2.net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import javax.crypto.Cipher;
import javax.crypto.ShortBufferException;

/** Runs the bytes of a connection through a stream cipher, for {@link NettyEncryptingEncoder} and {@link NettyEncryptingDecoder}. */
public class NettyEncryptionTranslator {
    private final Cipher cipher;
    private byte[] inputBuffer = new byte[0];
    private byte[] outputBuffer = new byte[0];

    protected NettyEncryptionTranslator(Cipher cipher) {
        this.cipher = cipher;
    }

    /** Takes what is readable; the array is reused and may be longer than that. */
    private byte[] take(ByteBuf in, int length) {
        if (inputBuffer.length < length) inputBuffer = new byte[length];
        in.readBytes(inputBuffer, 0, length);
        return inputBuffer;
    }

    protected ByteBuf decipher(ChannelHandlerContext context, ByteBuf in) throws ShortBufferException {
        int length = in.readableBytes();
        byte[] bytes = take(in, length);
        ByteBuf out = context.alloc().heapBuffer(cipher.getOutputSize(length));
        out.writerIndex(cipher.update(bytes, 0, length, out.array(), out.arrayOffset()));
        return out;
    }

    protected void cipher(ByteBuf in, ByteBuf out) throws ShortBufferException {
        int length = in.readableBytes();
        byte[] bytes = take(in, length);
        int size = cipher.getOutputSize(length);
        if (outputBuffer.length < size) outputBuffer = new byte[size];
        out.writeBytes(outputBuffer, 0, cipher.update(bytes, 0, length, outputBuffer));
    }
}
