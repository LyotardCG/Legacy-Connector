package org.kylebeep.legacyconnector.core.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.ByteBufCodecs;
import org.junit.jupiter.api.Test;

class LegacyPayloadLimitsTest {
    private static LegacyPayload of(String family, int size) {
        return new LegacyPayload(family, "channel", 3, new byte[size]);
    }

    @Test
    void aServerTakesWhatTheOldVersionsTook() {
        for (String family : new String[] {"1.7.10", "1.7.10-fml", "1.12.2", "1.12.2-fml", "b1.7.3-keys"}) {
            assertTrue(LegacyNetwork.fits(of(family, 0), true));
            assertTrue(LegacyNetwork.fits(of(family, 32767), true));
            assertFalse(LegacyNetwork.fits(of(family, 1 << 20), true));
            assertTrue(LegacyNetwork.fits(of(family, 5 << 20), false), "a server's messages keep their size");
        }
        assertTrue(LegacyNetwork.fits(of("b1.7.3", 1 << 20), true));
        assertTrue(LegacyNetwork.fits(of("b1.7.3-gui", 70000), true));
        assertFalse(LegacyNetwork.fits(of("b1.7.3-gui", 1 << 20), true));
    }

    @Test
    void messagesPassTheCodecUnchanged() {
        var buf = Unpooled.buffer();
        var sent = new LegacyPayload("1.12.2-fml", "c".repeat(2000), -7, new byte[100_000]);
        LegacyPayload.CODEC.encode(buf, sent);
        var got = LegacyPayload.CODEC.decode(buf);
        assertEquals(sent.version(), got.version());
        assertEquals(sent.channel(), got.channel());
        assertEquals(-7, got.discriminator());
        assertArrayEquals(sent.data(), got.data());
    }

    @Test
    void namesHaveALength() {
        for (int[] lengths : new int[][] {{65, 5}, {5, 4097}}) {
            var buf = Unpooled.buffer();
            ByteBufCodecs.STRING_UTF8.encode(buf, "f".repeat(lengths[0]));
            ByteBufCodecs.STRING_UTF8.encode(buf, "c".repeat(lengths[1]));
            ByteBufCodecs.VAR_INT.encode(buf, 0);
            ByteBufCodecs.BYTE_ARRAY.encode(buf, new byte[0]);
            assertThrows(RuntimeException.class, () -> LegacyPayload.CODEC.decode(buf));
        }
    }
}
