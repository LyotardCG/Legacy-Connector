package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;

/** The strings of LWJGL's unchecked {@code nglShaderSource} (a mod's own pointer array, as Flywheel 0.2's {@code GlCompat} builds it). */
class ShaderSourcePointersTest {
    @Test
    void readsTerminatedAndCountedStrings() {
        ByteBuffer a = MemoryUtil.memUTF8("varying vec2 v2f_uv;\n", true);
        ByteBuffer b = MemoryUtil.memUTF8("void main() {}", false);
        PointerBuffer strings = MemoryUtil.memAllocPointer(2);
        ByteBuffer lengths = MemoryUtil.memAlloc(8);
        try {
            strings.put(0, a).put(1, b);
            // no lengths: every string NUL-terminated
            CharSequence[] one = ShaderCompat1201.sources(1, strings.address(), 0L);
            assertEquals("varying vec2 v2f_uv;\n", one[0].toString());
            // lengths: a negative one means NUL-terminated, else that many bytes
            lengths.putInt(0, -1).putInt(4, b.remaining());
            CharSequence[] two = ShaderCompat1201.sources(2, strings.address(), MemoryUtil.memAddress(lengths));
            assertEquals("varying vec2 v2f_uv;\n", two[0].toString());
            assertEquals("void main() {}", two[1].toString());
        } finally {
            MemoryUtil.memFree(a);
            MemoryUtil.memFree(b);
            MemoryUtil.memFree(strings);
            MemoryUtil.memFree(lengths);
        }
    }
}
