package legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * 1.8's copy of a quad for the block breaking overlay (gone in 1.9). The texture lies on the block, not on the quad: each vertex gets its UV from its position
 * and the side the quad faces, whatever part of its own texture it showed. {@link BakedQuadRetextured} of 1.9 moves the quad's UV over instead.
 */
public class BreakingFour extends BakedQuad {
    private static final int ITEM_STRIDE = 7;
    private final TextureAtlasSprite texture;

    public BreakingFour(BakedQuad quad, TextureAtlasSprite textureIn) {
        super(quad.getVertexData().clone(), quad.tintIndex, mcc$side(quad), quad.getSprite(), quad.applyDiffuseLighting, quad.format);
        this.texture = textureIn;
        int stride = mcc$stride(format), uv = format != null && format.hasUvOffset(0) ? format.getUvOffsetById(0) / 4 : 4;
        for (int at = 0; at < 4 * stride; at += stride) remapVertex(at, at + uv);
    }

    private static int mcc$stride(legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat format) {
        return format == null ? ITEM_STRIDE : format.getIntegerSize();
    }

    /** From the vertices as in 1.8; the bakery reads the layout of 1.8's quads only, a longer one (Forge) names its side itself. */
    private static legacyconnector.v1_12_2.net.minecraft.util.EnumFacing mcc$side(BakedQuad quad) {
        return mcc$stride(quad.format) == ITEM_STRIDE || quad.getFace() == null ? FaceBakery.getFacingFromVertexData(quad.getVertexData()) : quad.getFace();
    }

    private void remapVertex(int position, int uv) {
        float x = Float.intBitsToFloat(vertexData[position]), y = Float.intBitsToFloat(vertexData[position + 1]), z = Float.intBitsToFloat(vertexData[position + 2]);
        float u = switch (face) {
            case DOWN, UP, SOUTH -> x;
            case NORTH -> 1.0F - x;
            case WEST -> z;
            case EAST -> 1.0F - z;
        };
        float v = switch (face) {
            case UP -> z;
            case DOWN -> 1.0F - z;
            default -> 1.0F - y;
        };
        vertexData[uv] = Float.floatToRawIntBits(texture.getInterpolatedU(u * 16.0F));
        vertexData[uv + 1] = Float.floatToRawIntBits(texture.getInterpolatedV(v * 16.0F));
    }

    @Override
    public TextureAtlasSprite getSprite() {
        return texture;
    }
}
