package org.kylebeep.legacyconnector.core.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.forge.compat.network.CustomPacketPayload;

/** One legacy packet: the family (version), the legacy channel, its discriminator and the raw bytes. */
public record LegacyPayload(String version, String channel, int discriminator, byte[] data) implements CustomPacketPayload {
    public static final Type<LegacyPayload> TYPE = new Type<>(new ResourceLocation("legacyconnector", "legacy"));

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(version);
        buf.writeUtf(channel);
        buf.writeVarInt(discriminator);
        buf.writeByteArray(data);
    }

    public static LegacyPayload read(FriendlyByteBuf buf) {
        return new LegacyPayload(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readByteArray());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
