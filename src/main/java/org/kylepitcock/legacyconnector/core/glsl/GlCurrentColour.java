package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

/**
 * GL 1.x's current colour, kept apart from 1.21.1's shader colour. GL coloured a vertex with the current colour only when the draw had no colour
 * array (a {@code glBegin} batch's vertices, a {@code POSITION_TEX} draw); a draw with colours per vertex ignored it. 1.21.1's shader colour multiplies
 * every draw, so a legacy mod's raw {@code glColor} written there tinted whatever the game drew next (the held item after Light Overlay's crosses).
 * Here a raw {@code glColor} (outside {@code glBegin}) and the colour a batch ends with set only the current colour; setting the shader colour (the
 * game's code, a legacy {@code RenderSystem.color4f}, which in 1.16 was {@code GlStateManager.color4f}, a GL colour call) sets both, as 1.16's code
 * reset GL's colour before its own draws. A legacy mod's own draw without colours per vertex ({@link #legacyDraw}) is drawn with the current colour.
 * Render thread only.
 */
public final class GlCurrentColour {
    private GlCurrentColour() {}

    private static final float[] CURRENT = {1, 1, 1, 1};
    /** Set while the layer itself sets the shader colour for a draw: the current colour does not follow. */
    private static boolean own;
    /** Set around a legacy mod's own draw. */
    private static int legacy;
    private static float[] saved;

    /** The shader colour was set: GL's current colour follows (the mixin on {@code RenderSystem._setShaderColor}). */
    public static void followShader(float r, float g, float b, float a) {
        if (own) return;
        CURRENT[0] = r;
        CURRENT[1] = g;
        CURRENT[2] = b;
        CURRENT[3] = a;
    }

    /** A raw {@code glColor} outside {@code glBegin}, or the colour a batch ended with: GL's current colour only. */
    public static void set(float r, float g, float b, float a) {
        CURRENT[0] = r;
        CURRENT[1] = g;
        CURRENT[2] = b;
        CURRENT[3] = a;
    }

    public static float[] get() {
        return CURRENT.clone();
    }

    /** Sets the shader colour for the layer's own use (a batch drawn with white): GL's current colour stays. */
    public static void shaderColour(float r, float g, float b, float a) {
        own = true;
        try {
            RenderSystem.setShaderColor(r, g, b, a);
        } finally {
            own = false;
        }
    }

    /** Runs a legacy mod's own draw: one made without colours per vertex takes GL's current colour ({@link #beforeDraw}). */
    public static void legacyDraw(Runnable draw) {
        legacy++;
        try {
            draw.run();
        } finally {
            legacy--;
        }
    }

    /**
     * Before a buffer draw: a legacy mod's draw with format {@code format} that has no colour per vertex is drawn with the current colour when it
     * differs from the shader colour ({@link #afterDraw} restores the shader colour).
     */
    public static void beforeDraw(VertexFormat format) {
        if (legacy == 0 || format == null || format.contains(VertexFormatElement.COLOR)) return;
        applyCurrent();
    }

    /** The current colour as the shader colour for one draw, when it differs (a legacy draw without colours per vertex). */
    public static void applyCurrent() {
        float[] shader = RenderSystem.getShaderColor();
        if (saved != null || (shader[0] == CURRENT[0] && shader[1] == CURRENT[1] && shader[2] == CURRENT[2] && shader[3] == CURRENT[3])) return;
        saved = shader.clone();
        shaderColour(CURRENT[0], CURRENT[1], CURRENT[2], CURRENT[3]);
    }

    /** After the draw: the shader colour {@link #applyCurrent} replaced is back. */
    public static void afterDraw() {
        if (saved == null) return;
        float[] s = saved;
        saved = null;
        shaderColour(s[0], s[1], s[2], s[3]);
    }
}
