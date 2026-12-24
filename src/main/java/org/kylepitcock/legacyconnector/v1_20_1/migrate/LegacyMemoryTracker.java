package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

/**
 * Minecraft 1.20.1's {@code com.mojang.blaze3d.platform.MemoryTracker} (removed in 1.21): native buffers from LWJGL's allocator, as it handed out. The
 * caller frees them with {@code MemoryUtil.memFree}, as it did.
 */
public final class LegacyMemoryTracker {
    private LegacyMemoryTracker() {
    }

    public static ByteBuffer create(int size) {
        return MemoryUtil.memAlloc(size);
    }

    public static ByteBuffer resize(ByteBuffer buffer, int size) {
        return MemoryUtil.memRealloc(buffer, size);
    }
}
