package legacyconnector.v1_6_4.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.render.CCModel;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;

/** CodeChickenLib for 1.6.4: sets a vertex's colour or light just before it is added. The model is null for a face drawn without one. */
public interface IVertexModifier {
    void applyModifiers(CCModel model, Tessellator tessellator, Vector3 vec, UV uv, Vector3 normal, int i);

    boolean needsNormals();
}
