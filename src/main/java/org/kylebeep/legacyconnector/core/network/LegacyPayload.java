package org.kylebeep.legacyconnector.core.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.forge.compat.network.CustomPacketPayload;

/** One legacy packet: the family (version), the legacy channel, its discriminator and the raw bytes. */
public record LegacyPayload(String version, String channel, int discriminator, byte[] data) implements CustomPacketPayload {
    public static final Type<LegacyPayload> TYPE = new Type<>(new ResourceLocation("legacyconnector", "legacy"));
    /** The layer's own family names are short. */
    static final int MAX_FAMILY = 64;
    /** Channel names and ids are short too, but entity views list their changed values here. */
    static final int MAX_CHANNEL = 4096;

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(version, MAX_FAMILY);
        buf.writeUtf(channel, MAX_CHANNEL);
        buf.writeVarInt(discriminator);
        buf.writeByteArray(data);
    }

    public static LegacyPayload read(FriendlyByteBuf buf) {
        return new LegacyPayload(buf.readUtf(MAX_FAMILY), buf.readUtf(MAX_CHANNEL), buf.readVarInt(), buf.readByteArray());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
