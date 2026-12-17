package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.RenderStateShard;

/** 1.16's {@code RenderStateShard.ShadeModelStateShard} (flat or smooth shading): gone with the fixed-function pipeline in 1.17, a shard that does nothing. */
public class ShadeModelStateShard1165 extends RenderStateShard {
    public ShadeModelStateShard1165(boolean smooth) {
        super("shade_model", () -> {}, () -> {});
    }
}
