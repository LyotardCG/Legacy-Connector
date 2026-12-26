package legacyconnector.v1_20_1.net.minecraftforge.network;

import net.minecraft.network.FriendlyByteBuf;

/** Forge 36-47's message with one server config file; mods also send it over their own channel to sync a config again after a change. */
public class HandshakeMessages$S2CConfigData extends HandshakeMessages$LoginIndexedMessage {
    private final String fileName;
    private final byte[] fileData;

    public HandshakeMessages$S2CConfigData(final String configFileName, final byte[] configFileData) {
        this.fileName = configFileName;
        this.fileData = configFileData;
    }

    public void encode(final FriendlyByteBuf buffer) {
        buffer.writeUtf(fileName);
        buffer.writeByteArray(fileData);
    }

    public static HandshakeMessages$S2CConfigData decode(final FriendlyByteBuf buffer) {
        return new HandshakeMessages$S2CConfigData(buffer.readUtf(32767), buffer.readByteArray());
    }

    public String getFileName() {
        return fileName;
    }

    public byte[] getBytes() {
        return fileData;
    }
}
