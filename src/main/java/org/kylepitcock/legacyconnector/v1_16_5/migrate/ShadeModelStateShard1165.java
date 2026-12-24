package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.RenderStateShard;

/**
 * 1.16's {@code RenderStateShard.ShadeModelStateShard} (flat or smooth shading): gone with the fixed-function pipeline in 1.17, so the shard itself does
 * nothing; a render type built with flat shading has its draws made flat ({@link RenderTypes1165}, {@code FlatShading}).
 */
public class ShadeModelStateShard1165 extends RenderStateShard {
    final boolean smooth;

    public ShadeModelStateShard1165(boolean smooth) {
        super("shade_model", () -> {}, () -> {});
        this.smooth = smooth;
    }
}
