package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.RenderStateShard;

/** 1.16's {@code RenderStateShard.FogStateShard}: 1.17's shaders apply the fog, so the mod's setup and clear code is kept but no longer needed for it. */
public class FogStateShard1165 extends RenderStateShard {
    public FogStateShard1165(String name, Runnable setup, Runnable clear) {
        super(name, setup, clear);
    }
}
