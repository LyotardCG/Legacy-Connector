package legacyconnector.v1_6_4.facade.codechicken.lib.render;

import legacyconnector.v1_6_4.codechicken.lib.render.IUVTransformation;
import legacyconnector.v1_6_4.codechicken.lib.render.IVertexModifier;
import legacyconnector.v1_7_10.codechicken.lib.render.IFaceRenderer;
import legacyconnector.v1_7_10.codechicken.lib.render.Vertex5;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rotation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Transformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;

/** Facade of the 1.7.10 shim's {@code RenderUtils} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class RenderUtils {
    private RenderUtils() {}

    /**
     * Gives the box's faces to the renderer, except those whose bit is set in the mask. A face that lies inside the block has its side + 6, and a face's u
     * starts at twice the side (see {@link legacyconnector.v1_6_4.codechicken.lib.render.MultiIconTransformation}).
     */
    public static void renderBlock(Cuboid6 bounds, int sideMask, IFaceRenderer renderer) {
        boolean[] inside = {bounds.min.y > 0, bounds.max.y < 1, bounds.min.z > 0, bounds.max.z < 1, bounds.min.x > 0, bounds.max.x < 1};
        Vertex5[] face = new Vertex5[4];
        for (int side = 0; side < 6; side++) {
            if ((sideMask & 1 << side) != 0) continue;
            legacyconnector.v1_7_10.codechicken.lib.render.CCModel.face(face, 0, bounds, side);
            for (Vertex5 v : face) v.uv.set(v.uv.u + side * 2, v.uv.v, 0);
            renderer.renderFace(face, inside[side] ? side + 6 : side);
        }
    }

    public static void renderBlock(Cuboid6 bounds, int sideMask, Transformation t, IUVTransformation u, IVertexModifier m) {
        renderBlock(bounds, sideMask, (face, side) -> {
            for (int i = 0; i < face.length; i++) CCModel.vertex(null, face[i], Rotation.axes[side % 6], t, u, m, i);
        });
    }
}
