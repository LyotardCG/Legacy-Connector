package legacyconnector.v1_12_2.net.minecraft.util;

import legacyconnector.v1_12_2.net.minecraft.network.EnumPacketDirection;

/** 1.8's name of {@link legacyconnector.v1_12_2.net.minecraft.network.NettyPacketDecoder}. */
public class MessageDeserializer extends legacyconnector.v1_12_2.net.minecraft.network.NettyPacketDecoder {
    public MessageDeserializer(EnumPacketDirection direction) {
        super(direction);
    }
}
