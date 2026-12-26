package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;

/** The texts above and below the player list. */
public class SPacketPlayerListHeaderFooter implements Packet<INetHandlerPlayClient> {
    private ITextComponent header;
    private ITextComponent footer;

    public ITextComponent getHeader() {
        return header;
    }

    public ITextComponent getFooter() {
        return footer;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        header = buf.readTextComponent();
        footer = buf.readTextComponent();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeTextComponent(header);
        buf.writeTextComponent(footer);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handlePlayerListHeaderFooter(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        var empty = net.minecraft.network.chat.Component.empty();
        return new net.minecraft.network.protocol.game.ClientboundTabListPacket(header == null ? empty : header.mcc$modern(), footer == null ? empty : footer.mcc$modern());
    }
}
