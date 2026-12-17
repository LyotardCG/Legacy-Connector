package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.RenderStateShard;

/** 1.16's {@code RenderStateShard.DiffuseLightingStateShard}: 1.17's shaders light by themselves, a shard that does nothing. */
public class DiffuseLightingStateShard1165 extends RenderStateShard {
    public DiffuseLightingStateShard1165(boolean enabled) {
        super("diffuse_lighting", () -> {}, () -> {});
    }
}
