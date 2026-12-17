package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.RenderStateShard;

/** 1.16's {@code RenderStateShard.AlphaStateShard} (the alpha test cut-off): 1.17 moved the alpha test into the shaders, so the shard does nothing ({@link RenderTypes1165}). */
public class AlphaStateShard1165 extends RenderStateShard {
    public AlphaStateShard1165(float cutoff) {
        super("alpha", () -> {}, () -> {});
    }
}
