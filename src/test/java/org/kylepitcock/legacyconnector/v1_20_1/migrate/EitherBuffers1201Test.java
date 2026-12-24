package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.datafixers.util.Either;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/** {@code FriendlyByteBuf.writeEither/readEither} of 1.19.2-1.20.4 mods: vanilla's layout (a boolean for left, then the value) and a round trip. */
class EitherBuffers1201Test {
    @Test
    void leftAndRightRoundTrip() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        Members1201Compat.<Integer, String>writeEither(buf, Either.left(42), FriendlyByteBuf::writeVarInt, FriendlyByteBuf::writeUtf);
        Members1201Compat.<Integer, String>writeEither(buf, Either.right("hi"), FriendlyByteBuf::writeVarInt, FriendlyByteBuf::writeUtf);
        assertEquals(1, buf.getByte(0), "left is written as true");
        assertEquals(Either.left(42), Members1201Compat.readEither(buf, FriendlyByteBuf::readVarInt, FriendlyByteBuf::readUtf));
        assertEquals(Either.right("hi"), Members1201Compat.readEither(buf, FriendlyByteBuf::readVarInt, FriendlyByteBuf::readUtf));
        assertEquals(0, buf.readableBytes());
    }
}
