package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;

/** Forge 1.8's mark of a quad whose vertices have colours of their own, which 1.8's item renderer otherwise wrote over. */
public interface IColoredBakedQuad {
    class ColoredBakedQuad extends BakedQuad implements IColoredBakedQuad {
        /** 1.8's quads did not know their texture. */
        public ColoredBakedQuad(int[] vertexDataIn, int tintIndexIn, EnumFacing faceIn) {
            super(vertexDataIn, tintIndexIn, faceIn, null);
        }
    }
}
