package legacyconnector.v1_12_2.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;

/** The player swings an arm. */
public class CPacketAnimation implements Packet<INetHandlerPlayServer> {
    private EnumHand hand;

    /** To be read into; also 1.8's packet, which had one arm: no hand is the main one. */
    public CPacketAnimation() {
    }

    public CPacketAnimation(EnumHand handIn) {
        hand = handIn;
    }

    public EnumHand getHand() {
        return hand;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        hand = buf.readEnumValue(EnumHand.class);
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeEnumValue(hand == null ? EnumHand.MAIN_HAND : hand);
    }

    @Override
    public void processPacket(INetHandlerPlayServer handler) {
        handler.handleAnimation(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return new net.minecraft.network.protocol.game.ServerboundSwingPacket((hand == null ? EnumHand.MAIN_HAND : hand).mcc$modern());
    }
}
