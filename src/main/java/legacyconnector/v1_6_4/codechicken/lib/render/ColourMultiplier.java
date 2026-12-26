package legacyconnector.v1_6_4.codechicken.lib.render;

import legacyconnector.v1_6_4.facade.codechicken.lib.render.CCRenderState;
import legacyconnector.v1_7_10.codechicken.lib.colour.Colour;
import legacyconnector.v1_7_10.codechicken.lib.colour.ColourRGBA;
import legacyconnector.v1_7_10.codechicken.lib.render.CCModel;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;

/** The 1.6.4 library's class: the model's colours times one colour; a model without colours stays as it is. */
public class ColourMultiplier implements IVertexModifier {
    public Colour colour;

    public ColourMultiplier(Colour colour) {
        this.colour = colour;
    }

    public ColourMultiplier(int colour) {
        this(new ColourRGBA(colour));
    }

    @Override
    public void applyModifiers(CCModel model, Tessellator tessellator, Vector3 vec, UV uv, Vector3 normal, int i) {
        int[] colours = ColourModifier.colours(model);
        if (colours != null && CCRenderState.useModelColours()) CCRenderState.vertexColour(ColourRGBA.multiply(colours[i], colour.rgba()));
    }

    @Override
    public boolean needsNormals() {
        return false;
    }
}
