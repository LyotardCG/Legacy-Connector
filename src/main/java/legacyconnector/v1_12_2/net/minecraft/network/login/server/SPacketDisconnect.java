package legacyconnector.v1_12_2.net.minecraft.network.login.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.login.INetHandlerLoginClient;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;

/** The server refuses the login, with the reason. */
public class SPacketDisconnect implements Packet<INetHandlerLoginClient> {
    private ITextComponent reason;

    public SPacketDisconnect() {
    }

    public SPacketDisconnect(ITextComponent reasonIn) {
        this.reason = reasonIn;
    }

    public ITextComponent getReason() {
        return reason;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        reason = ITextComponent.Serializer.fromJsonLenient(buf.readString(32767));
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeTextComponent(reason);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return new net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket(reason == null ? net.minecraft.network.chat.Component.empty() : reason.mcc$modern());
    }

    @Override
    public void processPacket(INetHandlerLoginClient handler) {
        handler.handleDisconnect(this);
    }
}
