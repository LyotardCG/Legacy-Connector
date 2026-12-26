package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import legacyconnector.v1_12_2.net.minecraft.network.EnumPacketDirection;
import legacyconnector.v1_12_2.net.minecraft.network.NetworkManager;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog;

/** FML's debugging aid: writes the bytes of every packet of a connection to the log (debug level). */
public class PacketLoggingHandler {
    /**
     * Listens on the connection, behind the frame handlers. FML replaced those, and wrapped the packets of a connection inside one process; the game's
     * pipeline has the same frame names for both kinds, so one listener on each does.
     */
    public static void register(NetworkManager manager) {
        var pipeline = manager.channel().pipeline();
        boolean server = manager.getDirection() == EnumPacketDirection.SERVERBOUND;
        pipeline.addAfter("splitter", "fml:log_in", new ChannelInboundHandlerAdapter() {
            @Override
            public void channelRead(ChannelHandlerContext context, Object message) throws Exception {
                log(server ? "SERVER: C->S" : "CLIENT: S->C", message);
                super.channelRead(context, message);
            }
        });
        pipeline.addAfter("prepender", "fml:log_out", new ChannelDuplexHandler() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) throws Exception {
                log(server ? "SERVER: S->C" : "CLIENT: C->S", message);
                super.write(context, message, promise);
            }
        });
    }

    private static void log(String prefix, Object message) {
        if (message instanceof ByteBuf bytes) FMLLog.log.debug("{}:\n{}", prefix, ByteBufUtils.getContentDump(bytes.duplicate()));
    }
}
