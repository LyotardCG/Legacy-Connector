package org.kylepitcock.legacyconnector.v1_16_5.client.pipeline;

import net.minecraft.client.color.block.BlockColors;

/**
 * Forge 36's {@code VertexLighterSmoothAo}: {@link VertexLighterFlat1165} with smooth light and ambient occlusion, from NeoForge 21.1's
 * {@code SmoothQuadLighter} (Forge 36's light matrix and interpolation, carried on by NeoForge). The light of each vertex is the interpolated light at
 * its point; its colour is darkened by the ambient occlusion there ({@link #getAo}), as Forge 36's {@code updateColor} did.
 */
public class VertexLighterSmoothAo1165 extends VertexLighterFlat1165 {
    public VertexLighterSmoothAo1165(BlockColors colors) {
        super(colors, new Smooth(colors));
    }

    @Override
    protected void updateColor(float[] normal, float[] color, float x, float y, float z, float tint, int multiplier) {
        super.updateColor(normal, color, x, y, z, tint, multiplier);
        float a = getAo(x, y, z);
        color[0] *= a;
        color[1] *= a;
        color[2] *= a;
    }

    /** Forge 36's {@code calcLightmap(light, x, y, z)}: a light level matrix ({@code [axis][2][2][2]}, levels over 15) interpolated at a point. */
    protected float calcLightmap(float[][][][] light, float x, float y, float z) {
        return ((Smooth) light()).interpolate(light, x, y, z);
    }

    /** Forge 36's {@code getAo(x, y, z)}: the ambient occlusion at a point of the block (1 without a level). */
    protected float getAo(float x, float y, float z) {
        return brightness(x, y, z);
    }

    /** Forge 36: the block's offset and light matrix for the block now in {@link #blockInfo}; the lighter computes again for it. */
    @Override
    public void updateBlockInfo() {
        blockInfo.updateShift();
        blockInfo.updateLightMatrix();
        light().reset();
    }
}
