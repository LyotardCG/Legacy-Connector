package org.kylepitcock.legacyconnector.v1_16_5.client;

import org.kylepitcock.legacyconnector.core.glsl.FlatShading;

/**
 * GL's shade model as 1.16.5 left it, for the draws 1.16 mods make themselves (tesselator draws, immediate mode, display lists). 1.16.5's
 * {@code RenderState$ShadeModelState} set {@code GL_SMOOTH} or {@code GL_FLAT} in its setup and {@code RenderSystem.shadeModel(GL_FLAT)} in its clear
 * (javap of the 1.16.5 client), so after any render type was drawn GL was flat until code asked for smooth ({@code RenderSystem.shadeModel(7425)},
 * raw {@code glShadeModel}). The core profile has no shade model, so the layer keeps it: a 1.16 render type's setup sets it and its clear makes it
 * flat again, a frame starts flat (the last render type of the frame before left it so) and so does the HUD after the level. A draw made while it
 * is flat gives every primitive its provoking vertex's colour ({@link FlatShading}). Render thread only.
 */
public final class ShadeModel1165 {
    private ShadeModel1165() {}

    public static final int GL_FLAT = 0x1D00, GL_SMOOTH = 0x1D01;

    private static int mode = GL_FLAT;

    /** {@code RenderSystem.shadeModel}, {@code GlStateManager._shadeModel} and raw {@code glShadeModel}: another value is GL_INVALID_ENUM, ignored. */
    public static void shadeModel(int value) {
        if (value == GL_FLAT || value == GL_SMOOTH) mode = value;
    }

    public static int get() {
        return mode;
    }

    public static boolean flat() {
        return mode == GL_FLAT;
    }

    /** A 1.16 render state's clear (and the frame's start): {@code ShadeModelState}'s clear set flat. */
    public static void reset() {
        mode = GL_FLAT;
    }

    /**
     * Runs a 1.16 mod's own draw with the shade model armed for its upload, restoring what was armed before; a draw without colours per vertex
     * takes GL's current colour ({@link org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour}).
     */
    public static void draw(Runnable draw) {
        boolean before = FlatShading.armed();
        FlatShading.arm(flat());
        // 1.16 ran on a compatibility profile: its own line draws were as wide as glLineWidth asked (WideLines)
        boolean wideBefore = org.kylepitcock.legacyconnector.core.glsl.WideLines.arm(true);
        try {
            org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.legacyDraw(draw);
        } finally {
            FlatShading.arm(before);
            org.kylepitcock.legacyconnector.core.glsl.WideLines.arm(wideBefore);
        }
    }
}
