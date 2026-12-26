package legacyconnector.v1_12_2.net.minecraft.util;

import legacyconnector.v1_12_2.net.minecraft.network.EnumPacketDirection;

/** 1.8's name of {@link legacyconnector.v1_12_2.net.minecraft.network.NettyPacketEncoder}. */
public class MessageSerializer extends legacyconnector.v1_12_2.net.minecraft.network.NettyPacketEncoder {
    public MessageSerializer(EnumPacketDirection direction) {
        super(direction);
    }
}
