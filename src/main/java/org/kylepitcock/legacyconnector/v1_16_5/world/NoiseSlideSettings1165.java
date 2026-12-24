package org.kylepitcock.legacyconnector.v1_16_5.world;

/**
 * Forward stage A1: 1.16's {@code NoiseSlideSettings} (MCP {@code SlideSettings}), how a noise generator's density slides to a target at the top or
 * bottom of the world. 1.19 dropped the class; a 1.16 mod builds one for its own noise settings ({@link NoiseSettings1165}) and its generator reads
 * it back.
 */
public final class NoiseSlideSettings1165 {
    private final int target;
    private final int size;
    private final int offset;

    public NoiseSlideSettings1165(int target, int size, int offset) {
        this.target = target;
        this.size = size;
        this.offset = offset;
    }

    public int target() {
        return target;
    }

    public int size() {
        return size;
    }

    public int offset() {
        return offset;
    }
}
