package legacyconnector.v1_20_1.net.minecraftforge.network;

/** Forge's empty answer to a login message ({@code new C2SAcknowledge()} sent back by a mod's login handler). */
public class HandshakeMessages$C2SAcknowledge extends HandshakeMessages$LoginIndexedMessage {
    public void encode(net.minecraft.network.FriendlyByteBuf buffer) {
    }

    public static HandshakeMessages$C2SAcknowledge decode(net.minecraft.network.FriendlyByteBuf buffer) {
        return new HandshakeMessages$C2SAcknowledge();
    }
}
