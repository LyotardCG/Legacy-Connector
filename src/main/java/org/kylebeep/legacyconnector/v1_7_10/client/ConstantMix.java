package org.kylebeep.legacyconnector.v1_7_10.client;

import java.nio.FloatBuffer;

/**
 * The one texture combiner recipe the old game drew entities with: a unit that mixes what the units before it gave toward a constant colour, by that
 * colour's alpha ({@code GL_COMBINE_RGB = GL_INTERPOLATE} of constant, previous and constant alpha). RenderLivingBase laid the red of a hurt entity over
 * a model that way, and a mod's renderer that is no RenderLivingBase (one with a model format of its own) copied those calls to flash too. The core
 * profile has no combiner; the mix is the tint of {@link RenderContext#beginTint} from the constant colour being set until the unit combines otherwise.
 */
public final class ConstantMix {
    private static final int TEXTURE_ENV = 0x2300, ENV_COLOR = 0x2201, COMBINE_RGB = 0x8571, SOURCE0_RGB = 0x8580, INTERPOLATE = 0x8575, CONSTANT = 0x8576, PREVIOUS = 0x8578;

    private int unit = -1;
    private final int[] sources = new int[3];
    private boolean mixing;

    ConstantMix() {}

    /** {@code glTexEnvi}/{@code glTexEnvf} on the active unit. */
    public static void set(int target, int pname, int value) {
        if (target == TEXTURE_ENV) RenderContext.constantMix().change(RenderContext.activeUnit(), pname, value);
    }

    /** {@code glTexEnv} with a vector on the active unit. */
    public static void set(int target, int pname, FloatBuffer values) {
        if (target != TEXTURE_ENV || pname != ENV_COLOR || values == null || values.remaining() < 4) return;
        int at = values.position();
        RenderContext.constantMix().color(RenderContext.activeUnit(), values.get(at), values.get(at + 1), values.get(at + 2), values.get(at + 3));
    }

    private void change(int active, int pname, int value) {
        if (pname == COMBINE_RGB) {
            if (value == INTERPOLATE && active > 0) {
                unit = active;
                java.util.Arrays.fill(sources, 0);
            } else if (active == unit) {
                clear();
            }
        } else if (active == unit && pname >= SOURCE0_RGB && pname < SOURCE0_RGB + 3) {
            sources[pname - SOURCE0_RGB] = value;
        }
    }

    private void color(int active, float r, float g, float b, float share) {
        if (active != unit || sources[0] != CONSTANT || sources[1] != PREVIOUS || sources[2] != CONSTANT) return;
        end();
        // the overlay texture's red row is exactly the old hurt colour
        boolean hurt = r == 1.0F && g == 0.0F && b == 0.0F && Math.abs(share - 0.3F) < 0.01F;
        // another colour has a texel of its own there: the exact mix, where a tint could only darken
        int texel = hurt ? -1 : HitTint.coords(r, g, b, share);
        mixing = texel >= 0 ? RenderContext.beginOverlay(texel) : RenderContext.beginTint(hurt ? 0 : channel(share) << 24 | channel(r) << 16 | channel(g) << 8 | channel(b), hurt);
    }

    private static int channel(float v) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, v)) * 255.0F);
    }

    private void end() {
        if (mixing) RenderContext.endTint();
        mixing = false;
    }

    /** No unit mixes any more. */
    void clear() {
        end();
        unit = -1;
    }
}
