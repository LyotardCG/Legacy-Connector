package org.kylepitcock.legacyconnector.v1_12_2.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites.Site;

/**
 * Coremod hook places of 1.12.2's {@code EntityRenderer.updateLightmap} and {@code WorldProviderHell.generateLightBrightnessTable}, replayed in 1.21's
 * {@code LightTexture.updateLightTexture} (mixin {@code LightTextureHook1122Mixin}). 1.21 keeps 1.12.2's numbers: the sky factor {@code 0.95 + 0.05}, and
 * the final {@code colour * 0.96 + 0.03} is its {@code lerp(0.75 grey, 0.04)}, which is the same formula. Nothing here knows a mod.
 */
public final class CoremodLightmap1122 {
    private CoremodLightmap1122() {}

    private static final String LM = "net/minecraft/client/renderer/EntityRenderer.func_78472_g(F)V#";

    /** A constant of the method and its repeats ({@code @2}...): 1.12.2 builds the three colour channels with the same numbers, each patched apart. */
    private static Site constant(String label, String constant, int repeats) {
        String[] keys = new String[repeats];
        for (int i = 0; i < repeats; i++) keys[i] = LM + "const:" + constant + (i == 0 ? "" : "@" + (i + 1));
        return CoremodSites.site(label, new Class<?>[] {float.class}, keys).returns(float.class).plain();
    }

    public static final Site SKY_FACTOR = constant("lightmap sky factor (0.95)", "0.95", 1);
    public static final Site SKY_BASE = constant("lightmap sky base (0.05)", "0.05", 1);
    public static final Site COLOUR_FACTOR = constant("lightmap colour factor (0.96)", "0.96", 6);
    public static final Site COLOUR_BASE = constant("lightmap colour base (0.03)", "0.03", 6);
    /** The gamma setting as the lightmap reads it. Value: the setting. */
    public static final Site GAMMA = CoremodSites.site("lightmap gamma", new Class<?>[] {float.class},
            LM + "after:getfield net/minecraft/client/settings/GameSettings.field_74333_Y F").returns(float.class).plain();
    /** True leaves out the End's own bright lightmap. */
    public static final Site NO_END_LIGHT = CoremodSites.site("lightmap without the End's light", new Class<?>[0],
            LM + "after:invokevirtual net/minecraft/world/DimensionType.func_186068_a()I").returns(boolean.class);
    /** WorldProviderHell.generateLightBrightnessTable, first thing: true leaves out the Nether's ambient light. */
    public static final Site NO_NETHER_LIGHT = CoremodSites.site("Nether brightness table left out", new Class<?>[0],
            "net/minecraft/world/WorldProviderHell.func_76556_a()V#head").returns(boolean.class);
    /** The finished lightmap (256 ARGB colours, index sky * 16 + block) before it is uploaded: the hook answers the colours. */
    public static final Site LIGHTMAP = CoremodSites.site("lightmap colours", new Class<?>[] {int[].class},
            LM + "after:getfield net/minecraft/client/renderer/EntityRenderer.field_78513_d Lnet/minecraft/client/renderer/texture/DynamicTexture;")
            .returns(int[].class);
    /** The same, told the colours, the block light flicker and the boss darkening (now, before). */
    public static final Site LIGHTMAP_DONE = CoremodSites.site("lightmap finished", new Class<?>[] {int[].class, float.class, float.class, float.class},
            LM + "after:aload 0").returns(void.class);

    private static final boolean ANY = SKY_FACTOR.listed() || SKY_BASE.listed() || COLOUR_FACTOR.listed() || COLOUR_BASE.listed() || GAMMA.listed()
            || NO_END_LIGHT.listed() || NO_NETHER_LIGHT.listed() || LIGHTMAP.listed() || LIGHTMAP_DONE.listed();

    /** Initialises the sites (so the start report sees their keys). */
    public static void touch() {
    }

    public static boolean any() {
        return ANY;
    }

    /** The answer of a constant site, or the constant. */
    public static float constant(Site site, float value) {
        if (!site.listed() || !site.active()) return value;
        try {
            return site.replace(null, value) instanceof Number n ? n.floatValue() : value;
        } catch (RuntimeException | LinkageError e) {
            return value;
        }
    }

    /**
     * 1.21's {@code lerp(c, t)} toward a grey: the factor and base the hooks answer for 1.12.2's {@code v * 0.96 + 0.03}, as {t, c}: {@code v * (1 - t) + c * t}.
     * Computed once per lightmap update.
     */
    public static float[] colourLerp() {
        float factor = constant(COLOUR_FACTOR, 0.96F), base = constant(COLOUR_BASE, 0.03F);
        float t = 1.0F - factor;
        if (Math.abs(t) < 1.0E-6F) return new float[] {0.0F, 0.75F}; // factor 1: no pull toward grey (a base alone has no 1.21 counterpart; left out)
        return new float[] {t, base / t};
    }

    public static float gamma(float value) {
        return constant(GAMMA, value);
    }

    public static boolean endLight(boolean forced) {
        if (!forced || !NO_END_LIGHT.listed() || !NO_END_LIGHT.active()) return forced;
        Object[] a = NO_END_LIGHT.answer();
        return a == null || !Boolean.TRUE.equals(a[0]);
    }

    /** {@code getBrightness} without the dimension's ambient light, when the client is in the Nether and a hook leaves the Nether's table out. */
    public static float brightness(float value, int level) {
        if (!NO_NETHER_LIGHT.listed() || !NO_NETHER_LIGHT.active()) return value;
        var world = Minecraft.getInstance().level;
        if (world == null || world.dimension() != Level.NETHER) return value;
        Object[] a = NO_NETHER_LIGHT.answer();
        if (a == null || !Boolean.TRUE.equals(a[0])) return value;
        float f = level / 15.0F;
        return f / (4.0F - 3.0F * f); // 1.21's getBrightness with an ambient light of 0
    }

    /** Before the lightmap is uploaded: the hooks see (and may answer) the 256 colours. */
    public static void finished(NativeImage pixels, float flicker) {
        if (!LIGHTMAP.listed() && !LIGHTMAP_DONE.listed()) return;
        if (!LIGHTMAP.active() && !LIGHTMAP_DONE.active()) return;
        try {
            int[] colours = new int[256];
            for (int sky = 0; sky < 16; sky++) for (int block = 0; block < 16; block++) colours[sky * 16 + block] = argb(pixels.getPixelRGBA(block, sky));
            int[] before = colours.clone();
            if (LIGHTMAP.active() && LIGHTMAP.replace(null, colours) instanceof int[] answer && answer.length == 256) colours = answer;
            if (LIGHTMAP_DONE.active()) {
                var renderer = Minecraft.getInstance().gameRenderer;
                LIGHTMAP_DONE.fire(colours, flicker, renderer.getDarkenWorldAmount(1.0F), renderer.getDarkenWorldAmount(0.0F));
            }
            for (int i = 0; i < 256; i++) if (colours[i] != before[i]) pixels.setPixelRGBA(i & 15, i >> 4, abgr(colours[i]));
        } catch (RuntimeException | LinkageError e) {
            RenderErrors1122.report("running a coremod hook on the lightmap", e);
        }
    }

    private static int argb(int abgr) {
        return 0xFF000000 | (abgr & 0xFF) << 16 | (abgr >> 8 & 0xFF) << 8 | (abgr >> 16 & 0xFF);
    }

    private static int abgr(int argb) {
        return 0xFF000000 | (argb & 0xFF) << 16 | (argb >> 8 & 0xFF) << 8 | (argb >> 16 & 0xFF);
    }
}
