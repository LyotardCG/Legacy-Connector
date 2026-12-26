package legacyconnector.v1_6_4.facade.codechicken.lib.render;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/**
 * Facade of the 1.7.10 shim's {@code CCRenderState} for 1.6.4 mods. The library's 1.6.4 build had no pipeline: its colour and brightness went to the
 * Tessellator at once, for the vertices the mod adds itself. See {@code Hierarchy.facadeOf}. Never instantiated.
 */
public final class CCRenderState {
    private CCRenderState() {}

    public static boolean useNormals() {
        return legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.useNormals;
    }

    public static boolean useModelColours() {
        return legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.useColour;
    }

    /** The alpha every colour set through {@link #vertexColour} gets until {@link #clearAlphaOverride}. */
    public static void setAlpha(int alpha) {
        legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.alphaOverride = alpha & 0xFF;
    }

    public static void clearAlphaOverride() {
        legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.alphaOverride = -1;
    }

    /** The colour (0xRRGGBBAA) of the next vertices, with the alpha override applied. */
    public static void vertexColour(int colour) {
        mcc$legacy$setColour(withAlpha(colour, legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.alphaOverride));
    }

    public static void vertexColour(int r, int g, int b, int a) {
        int alpha = legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.alphaOverride;
        Tessellator.mcc$get$instance().setColorRGBA(r, g, b, alpha >= 0 ? alpha : a);
    }

    /** The colour with its alpha replaced, or as it is for a negative alpha (no override). */
    static int withAlpha(int colour, int alpha) {
        return alpha >= 0 ? colour & 0xFFFFFF00 | alpha : colour;
    }

    /** An opaque colour as 0xRRGGBB. */
    public static void setColourOpaque(int colour) {
        mcc$legacy$setColour(colour << 8 | 0xFF);
    }

    public static void mcc$legacy$setColour(int colour) {
        legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.setColour(colour);
        Tessellator.mcc$get$instance().setColorRGBA(colour >>> 24, colour >> 16 & 0xFF, colour >> 8 & 0xFF, colour & 0xFF);
    }

    public static void mcc$legacy$setBrightness(int brightness) {
        legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.setBrightness(brightness);
        Tessellator.mcc$get$instance().setBrightness(brightness);
    }

    /** The brightness the block at the position receives; the colour goes back to white with it. */
    public static void mcc$legacy$setBrightness(IBlockAccess world, int x, int y, int z) {
        mcc$legacy$setBrightness(world.getBlock(x, y, z).getMixedBrightnessForBlock(world, x, y, z));
        mcc$legacy$setColour(0xFFFFFFFF);
    }
}
