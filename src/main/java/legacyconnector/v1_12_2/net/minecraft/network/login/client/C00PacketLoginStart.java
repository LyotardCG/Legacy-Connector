package legacyconnector.v1_12_2.net.minecraft.network.login.client;

import com.mojang.authlib.GameProfile;

/** 1.8's name of {@link CPacketLoginStart}, for a jar that is not recognised as a 1.8 one (its classes keep their names). */
public class C00PacketLoginStart extends CPacketLoginStart {
    public C00PacketLoginStart() {
    }

    public C00PacketLoginStart(GameProfile profile) {
        super(profile);
    }
}
