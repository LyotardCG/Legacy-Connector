package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.RenderStateShard;

/**
 * 1.16's {@code RenderStateShard.FogStateShard}: 1.17's shaders apply the fog and the builder has no fog slot. A render type built with one draws with it
 * through its shader shard ({@link RenderTypes1165}): no fog, the frame's fog in black, or a mod's own fog shard, whose setup and clear code run around
 * the draw and whose GL fog calls decide the fog drawn.
 */
public class FogStateShard1165 extends RenderStateShard {
    public FogStateShard1165(String name, Runnable setup, Runnable clear) {
        super(name, setup, clear);
    }
}
