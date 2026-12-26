package legacyconnector.v1_6_4.codechicken.lib.lighting;

import legacyconnector.v1_6_4.codechicken.lib.render.IVertexModifier;
import legacyconnector.v1_6_4.facade.codechicken.lib.render.CCRenderState;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LC;
import legacyconnector.v1_7_10.codechicken.lib.render.CCModel;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/** The 1.6.4 library's class: the 1.7.10 one that also shades single vertices, where 1.7.10 has a render pipeline. */
public class LightMatrix extends legacyconnector.v1_7_10.codechicken.lib.lighting.LightMatrix implements IVertexModifier {
    public void computeAt(IBlockAccess world, int x, int y, int z) {
        locate(world, x, y, z);
    }

    /** The colour (0xRRGGBBAA) in the shade of the place on the block's side. */
    public void setColour(Tessellator tessellator, LC lc, int colour) {
        float[] a = ao(lc.side);
        float f = a[0] * lc.fa + a[1] * lc.fb + a[2] * lc.fc + a[3] * lc.fd;
        CCRenderState.vertexColour((int) ((colour >>> 24) * f), (int) ((colour >> 16 & 0xFF) * f), (int) ((colour >> 8 & 0xFF) * f), colour & 0xFF);
    }

    public void setBrightness(Tessellator tessellator, LC lc) {
        int[] b = brightness(lc.side);
        tessellator.setBrightness((int) (b[0] * lc.fa + b[1] * lc.fb + b[2] * lc.fc + b[3] * lc.fd) & 0xFF00FF);
    }

    @Override
    public void applyModifiers(CCModel model, Tessellator tessellator, Vector3 vec, UV uv, Vector3 normal, int i) {
        LC lc = new LC().compute(vec.copy().add(-pos.x, -pos.y, -pos.z), normal);
        int[] colours = model == null ? null : legacyconnector.v1_6_4.facade.codechicken.lib.render.CCModel.mcc$get$colours(model);
        setColour(tessellator, lc, colours == null ? -1 : colours[i]);
        setBrightness(tessellator, lc);
    }

    @Override
    public boolean needsNormals() {
        return true;
    }
}
