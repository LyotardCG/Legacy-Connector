package legacyconnector.v1_6_4.codechicken.lib.render;

import legacyconnector.v1_6_4.facade.codechicken.lib.render.CCRenderState;
import legacyconnector.v1_7_10.codechicken.lib.render.CCModel;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;

/** The 1.6.4 library's plain way to draw a model: with the colours it was given, if any. */
public class ColourModifier implements IVertexModifier {
    public static final ColourModifier instance = new ColourModifier();

    @Override
    public void applyModifiers(CCModel model, Tessellator tessellator, Vector3 vec, UV uv, Vector3 normal, int i) {
        int[] colours = colours(model);
        if (colours != null && CCRenderState.useModelColours()) CCRenderState.vertexColour(colours[i]);
    }

    static int[] colours(CCModel model) {
        return model == null ? null : legacyconnector.v1_6_4.facade.codechicken.lib.render.CCModel.mcc$get$colours(model);
    }

    @Override
    public boolean needsNormals() {
        return false;
    }
}
