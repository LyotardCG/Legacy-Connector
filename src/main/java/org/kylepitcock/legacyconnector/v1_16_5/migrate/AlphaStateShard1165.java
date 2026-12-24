package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.renderer.RenderStateShard;
import org.kylepitcock.legacyconnector.v1_16_5.client.AlphaTest1165;

/**
 * 1.16's {@code RenderStateShard.AlphaStateShard} (the alpha test cut-off, {@code GL_GREATER cutoff}; 0 = no test): 1.17 moved the alpha test into the
 * shaders. A state built through the composite builder draws with the cut-off ({@link RenderTypes1165}, which takes the shard out of the state). A mod's
 * own render type that runs its shards itself (a list of shards set up in turn) runs this one as 1.16's did: the setup switches the alpha test on with
 * {@code GL_GREATER cutoff}, or off for 0, and the clear switches it off with the default function; the state reaches the draws the type makes
 * ({@link AlphaTest1165}).
 */
public class AlphaStateShard1165 extends RenderStateShard {
    final float cutoff;

    public AlphaStateShard1165(float cutoff) {
        super("alpha", () -> {
            if (cutoff > 0.0F) {
                AlphaTest1165.enable();
                AlphaTest1165.alphaFunc(516, cutoff); // GL_GREATER
            } else {
                AlphaTest1165.disable();
            }
        }, () -> {
            AlphaTest1165.disable();
            AlphaTest1165.defaultAlphaFunc();
        });
        this.cutoff = cutoff;
    }
}
