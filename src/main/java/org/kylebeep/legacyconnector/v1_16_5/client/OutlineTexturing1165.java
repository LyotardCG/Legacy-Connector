package org.kylebeep.legacyconnector.v1_16_5.client;

import net.minecraft.client.renderer.RenderStateShard;
import org.kylebeep.legacyconnector.v1_16_5.migrate.TexEnv1165;

/**
 * 1.15 and 1.16's {@code RenderStateShard.OUTLINE_TEXTURING} ({@code RenderSystem.setupOutline}/{@code teardownOutline}): the texture unit's environment
 * takes the colour from the vertex and only the alpha from the texture, as an outline is drawn in one colour. The environment is kept in
 * {@link TexEnv1165}; the multi-texture program draws with it, a single-texture program modulates.
 */
public final class OutlineTexturing1165 {
    private static final int TEXTURE_ENV = 0x2300, ENV_MODE = 0x2200, COMBINE = 0x8570, MODULATE = 0x2100, REPLACE = 0x1E01;
    private static final int COMBINE_RGB = 0x8571, SOURCE0_RGB = 0x8580, OPERAND0_RGB = 0x8590;
    private static final int TEXTURE = 0x1702, PREVIOUS = 0x8578, CONSTANT = 0x8576, SRC_COLOR = 0x0300, SRC_ALPHA = 0x0302;

    private static RenderStateShard.TexturingStateShard shard;

    private OutlineTexturing1165() {}

    /** The one {@code OUTLINE_TEXTURING} shard (a render type compares its shards by identity). */
    public static synchronized RenderStateShard.TexturingStateShard outlineTexturing() {
        if (shard == null) shard = new RenderStateShard.TexturingStateShard("outline_texturing", OutlineTexturing1165::setup, OutlineTexturing1165::teardown);
        return shard;
    }

    static void setup() {
        env(ENV_MODE, COMBINE);
        env(COMBINE_RGB, REPLACE);
        source(0, PREVIOUS, SRC_COLOR);
    }

    static void teardown() {
        env(ENV_MODE, MODULATE);
        env(COMBINE_RGB, MODULATE);
        source(0, TEXTURE, SRC_COLOR);
        source(1, PREVIOUS, SRC_COLOR);
        source(2, CONSTANT, SRC_ALPHA);
    }

    private static void source(int i, int source, int operand) {
        env(SOURCE0_RGB + i, source);
        env(OPERAND0_RGB + i, operand);
    }

    private static void env(int name, int value) {
        TexEnv1165.set(TEXTURE_ENV, name, (float) value);
    }
}
