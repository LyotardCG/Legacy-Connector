package org.kylebeep.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.ShaderInstance;
import org.kylebeep.legacyconnector.compat.IrisState;
import org.kylebeep.legacyconnector.core.glsl.FixedFunctionPrograms;

/**
 * 1.16's alpha test for the draws a mod makes outside any render type (a {@code Tessellator}, client-side arrays). 1.16 tested alpha in GL's
 * fixed-function pipeline: {@code RenderSystem.enableAlphaTest()} / {@code disableAlphaTest()} / {@code alphaFunc(func, ref)} (and their
 * {@code GlStateManager} and raw {@code GL11} forms). 1.17 dropped the test and each core shader discards on its own: position_tex_color and
 * position_color_tex_lightmap below 0.1 alpha, position_tex and position_color at 0. A draw made with the test off (or with a function that keeps
 * alpha under 0.1) lost those texels, and one with a stricter test kept texels 1.16 dropped.
 * <p>
 * The state is the mod's own calls on top of the state 1.16's game code left at that point, which the layer does not run. In a block entity's
 * or an entity's renderer the test is off (they drew between render-type batches, and a batch's {@code AlphaState} clear switched it off); each
 * such renderer starts from that and the state around it comes back after it. Everywhere else, from each frame's start, {@code GL_GREATER 0.1}:
 * 1.16 switched it on for the HUD ({@code IngameGui}), particles, clouds and weather, and it is what the core shaders drew before. Render thread
 * only.
 * <p>
 * When the state drops what the format's core shader drops, the core shader draws as before; otherwise the fixed-function program of the format
 * ({@link FixedFunctionPrograms}, shared with the 1.7.10 and 1.12.2 shims, same rule {@link FixedFunctionPrograms#sameAlphaTest}) draws with the
 * state's test and otherwise as that core shader (no fog, no lighting). Under a shader pack the pack's program stays.
 */
public final class AlphaTest1165 {
    private AlphaTest1165() {}

    static final int GL_GREATER = 516, GL_GEQUAL = 518, GL_ALWAYS = 519;

    /** The states around the renderers being drawn ({@link #enterRenderer}): on, function, reference bits. */
    private static final long[] SAVED = new long[64];
    private static int depth;
    private static boolean on = true;
    private static int func = GL_GREATER;
    private static float ref = 0.1F;
    /** The mod itself switched the test on for what it draws now (not the state the game's own code leaves). */
    private static boolean asked;

    // ------------------------------------------------------------------ the mod's calls

    public static void enable() {
        on = true;
        asked = true;
    }

    public static void disable() {
        on = false;
        asked = false;
    }

    public static void alphaFunc(int glFunc, float reference) {
        func = glFunc;
        ref = reference;
    }

    public static void defaultAlphaFunc() {
        alphaFunc(GL_GREATER, 0.1F);
    }

    /** Raw {@code glEnable/glDisable(GL_ALPHA_TEST)}. */
    static void cap(boolean enabled) {
        on = enabled;
        asked = enabled;
    }

    // ------------------------------------------------------------------ the game's state at the layer's entry points

    /** Frame start: the default state (a mod's state of the last frame does not carry over; 1.16's game code reset it). */
    public static void frameStart() {
        if (RenderSystem.isOnRenderThread()) reset();
    }

    static void reset() {
        depth = 0;
        asked = false;
        on = true;
        func = GL_GREATER;
        ref = 0.1F;
    }

    /** A block entity's or entity's renderer starts: no alpha test, the default function. */
    public static void enterRenderer() {
        if (depth < SAVED.length) SAVED[depth] = (on ? 1L << 63 : 0L) | (long) (func & 0x7FFF) << 32 | Float.floatToRawIntBits(ref) & 0xFFFFFFFFL;
        depth++;
        asked = false;
        on = false;
        func = GL_GREATER;
        ref = 0.1F;
    }

    /** The renderer returned: the state around it again. */
    public static void leaveRenderer() {
        if (depth == 0) return;
        depth--;
        asked = false;
        if (depth >= SAVED.length) return;
        long v = SAVED[depth];
        on = v < 0;
        func = (int) (v >>> 32) & 0x7FFF;
        ref = Float.intBitsToFloat((int) v);
    }

    // ------------------------------------------------------------------ the draw

    /** The GL function in force ({@code GL_ALWAYS} when the test is off or the function is not one). */
    public static int glFunc() {
        return on && func >= 512 && func <= 519 ? func : GL_ALWAYS;
    }

    public static float ref() {
        return Math.max(0.0F, Math.min(1.0F, ref));
    }

    /**
     * The reference a draw with the mod's own program is tested against ("greater than"), negative for no test. GL tested after any fragment shader;
     * here only when the mod switched the test on itself around the draw: whether 1.16's game code had left it on is not known for certain, and a
     * full-screen pass that writes alpha 0 must not vanish. Functions other than GREATER and GEQUAL are not tested.
     */
    static float ownProgramRef() {
        if (!on || !asked) return -1.0F;
        return func == GL_GREATER ? ref() : func == GL_GEQUAL ? Math.max(0.0F, ref() - 1.0F / 512.0F) : -1.0F;
    }

    /**
     * What the core shader of {@code format} discards on its own: TRUE below 0.1 alpha, FALSE alpha 0, null nothing (or a format whose core
     * shader the layer does not stand in for).
     */
    static Boolean coreCutoff(VertexFormat format) {
        if (format == DefaultVertexFormat.POSITION_TEX_COLOR || format == DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP) return Boolean.TRUE;
        // the layer's 1.20.1 position_color_tex drops fragments under alpha 0.1 as position_tex_color does
        if (format == org.kylebeep.legacyconnector.v1_20_1.migrate.PositionColorTexClient1201.FORMAT) return Boolean.TRUE;
        if (format == DefaultVertexFormat.POSITION_TEX || format == DefaultVertexFormat.POSITION_COLOR) return Boolean.FALSE;
        return null;
    }

    /**
     * The program to draw {@code format} with in place of its core shader, configured with the state's alpha test, or null when the core shader
     * tests the same (or there is no program: fixed-function programs off, a shader pack, an unsupported format).
     */
    public static ShaderInstance program(VertexFormat format) {
        Boolean cutoff = coreCutoff(format);
        if (cutoff == null) return null;
        int f = glFunc();
        float r = ref();
        if (FixedFunctionPrograms.sameAlphaTest(cutoff, f, r)) return null;
        if (!FixedFunctionPrograms.enabled() || IrisState.overridingShaders()) return null;
        ShaderInstance program = FixedFunctionPrograms.get(format);
        if (program == null) return null;
        FixedFunctionPrograms.alpha(program, f, r, format.contains(VertexFormatElement.UV0));
        FixedFunctionPrograms.shading(program, false, format.contains(VertexFormatElement.UV2), false);
        FixedFunctionPrograms.texProj(program, null, null);
        FixedFunctionPrograms.clip(program, null, null);
        FixedFunctionPrograms.fog(program, FixedFunctionPrograms.FOG_NONE, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false);
        return program;
    }

    /** For tests: the state as (on, func, ref). */
    static String describe() {
        return on + " " + func + " " + ref + " depth " + depth;
    }
}
