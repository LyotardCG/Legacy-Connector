package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;

/**
 * The 1.20.1 work points of {@code ClientboundMapItemDataPacket}, which 1.21.1 made a record with a stream codec: {@code write(buf)} ran after the
 * packet wrote its fields and the buffer constructor after it read them, and mods appended data there (their own map markers). The layer puts both
 * back on the packet ({@code MapItemDataPacketLegacy1201Mixin}; {@code E} and {@code K} rows of mixin-targets.tsv) and the packet's codec calls
 * them after its own fields. With no legacy injection they do nothing, and the packet is the vanilla one on the wire.
 */
public interface LegacyMapPacket1201 {
    /** The old {@code write(buf)}: legacy injections write after the packet's fields. */
    void write(FriendlyByteBuf buf);

    /** The old buffer constructor's end: legacy injections read what they wrote. */
    void lc$read(FriendlyByteBuf buf);

    /** The packet's codec, followed by the old work points. */
    static StreamCodec<RegistryFriendlyByteBuf, ClientboundMapItemDataPacket> wrap(StreamCodec<RegistryFriendlyByteBuf, ClientboundMapItemDataPacket> codec) {
        return new StreamCodec<>() {
            @Override
            public ClientboundMapItemDataPacket decode(RegistryFriendlyByteBuf buf) {
                ClientboundMapItemDataPacket packet = codec.decode(buf);
                ((LegacyMapPacket1201) (Object) packet).lc$read(buf);
                return packet;
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, ClientboundMapItemDataPacket packet) {
                codec.encode(buf, packet);
                ((LegacyMapPacket1201) (Object) packet).write(buf);
            }
        };
    }
}
