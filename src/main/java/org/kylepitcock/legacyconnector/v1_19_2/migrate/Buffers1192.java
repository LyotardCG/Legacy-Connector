package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;

/**
 * {@code FriendlyByteBuf.writeWithCodec(codec, value)} and {@code readWithCodec(codec)} of 1.16 to 1.19.2 wrote the value as NBT. 1.20.2 has a method
 * of that shape that writes JSON as one string of at most 32767 characters ({@code writeJsonWithCodec}), so a large value (Oh The Biomes You'll Go's
 * biome tracker packet: about 64000 characters in the ATM 7 pack) failed to send and the player could not join. They keep writing NBT, as 1.20.1's
 * {@code writeWithCodec(NbtOps, codec, value)}; both sides are the same hosted mod, so they agree on the format.
 */
public final class Buffers1192 {
    private Buffers1192() {}

    public static <T> void writeWithCodec(FriendlyByteBuf buf, Codec<T> codec, T value) {
        buf.writeWithCodec(NbtOps.INSTANCE, codec, value);
    }

    public static <T> T readWithCodec(FriendlyByteBuf buf, Codec<T> codec) {
        return buf.readWithCodec(NbtOps.INSTANCE, codec, org.kylepitcock.legacyconnector.core.network.PeerNbt.accounterFor(buf));
    }
}
