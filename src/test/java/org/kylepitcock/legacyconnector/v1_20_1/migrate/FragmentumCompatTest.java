package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;

/** The arguments {@link FragmentumCompat} makes for the 1.21.1 {@code PacketPayload.Info} from a 1.20.1 one. */
class FragmentumCompatTest {
    static final class SyncPayload {}

    static final class OtherPayload {}

    @Test
    void oneClassAlwaysHasOneTypeAndTwoClassesTwo() {
        CustomPacketPayload.Type<?> a = FragmentumCompat.payloadType(SyncPayload.class);
        assertSame(a, FragmentumCompat.payloadType(SyncPayload.class));
        assertEquals("legacyconnector", a.id().getNamespace());
        assertEquals("fragmentum/" + SyncPayload.class.getName().toLowerCase().replace('$', '_'), a.id().getPath());
        assertNotEquals(a.id(), FragmentumCompat.payloadType(OtherPayload.class).id());
    }

    @Test
    void theCodecRunsTheModsEncoderAndDecoder() {
        BiConsumer<String, FriendlyByteBuf> encoder = (value, buf) -> buf.writeUtf(value);
        Function<FriendlyByteBuf, String> decoder = FriendlyByteBuf::readUtf;
        StreamCodec<RegistryFriendlyByteBuf, Object> codec = FragmentumCompat.codec(encoder, decoder);
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        codec.encode(buf, "hello");
        assertEquals("hello", codec.decode(buf));
    }

    @Test
    void theHandlerGetsThePlayerAndThePayload() {
        List<Object> seen = new ArrayList<>();
        BiConsumer<Player, Object> mods = (player, payload) -> seen.add(payload);
        FragmentumCompat.handler(mods).accept(null, "payload");
        assertEquals(List.of("payload"), seen);
    }
}
