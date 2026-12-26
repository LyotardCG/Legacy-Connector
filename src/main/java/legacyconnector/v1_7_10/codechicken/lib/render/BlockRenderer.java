package legacyconnector.v1_7_10.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.lighting.LC;
import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;

/** CodeChickenLib's block box renderer: faces and cuboids drawn through the render state, with the pipeline that is set. */
public class BlockRenderer {
    /** A single face of a block: four vertices, the side they belong to and, once computed, their light coordinates. */
    public static class BlockFace implements CCRenderState.IVertexSource {
        public Vertex5[] verts = {new Vertex5(), new Vertex5(), new Vertex5(), new Vertex5()};
        public LC[] lightCoords = {new LC(), new LC(), new LC(), new LC()};
        public boolean lcComputed;
        public int side;

        @Override
        public Vertex5[] getVertices() {
            return verts;
        }

        @SuppressWarnings("unchecked")
        @Override
        public <T> T getAttributes(CCRenderState.VertexAttribute<T> attr) {
            return lcComputed && attr == CCRenderState.lightCoordAttrib ? (T) lightCoords : null;
        }

        @Override
        public boolean hasAttribute(CCRenderState.VertexAttribute<?> attr) {
            return attr == CCRenderState.sideAttrib || lcComputed && attr == CCRenderState.lightCoordAttrib;
        }

        @Override
        public void prepareVertex() {
            CCRenderState.side = side;
        }

        /** Sets the face to the given side of the cuboid. */
        public BlockFace loadCuboidFace(Cuboid6 c, int side) {
            this.side = side;
            CCModel.face(verts, 0, c, side);
            lcComputed = false;
            return this;
        }

        public BlockFace computeLightCoords() {
            if (!lcComputed) {
                for (int i = 0; i < 4; i++) lightCoords[i].compute(verts[i].vec, side);
                lcComputed = true;
            }
            return this;
        }
    }

    /** A whole block: four vertices for each side, in side order. */
    public static class FullBlock implements CCRenderState.IVertexSource {
        public Vertex5[] verts = CCModel.quadModel(24).generateBlock(0, Cuboid6.full).verts;
        public LC[] lightCoords = new LC[24];

        public FullBlock() {
            for (int i = 0; i < 24; i++) lightCoords[i] = new LC().compute(verts[i].vec, i / 4);
        }

        @Override
        public Vertex5[] getVertices() {
            return verts;
        }

        @SuppressWarnings("unchecked")
        @Override
        public <T> T getAttributes(CCRenderState.VertexAttribute<T> attr) {
            return attr == CCRenderState.lightCoordAttrib ? (T) lightCoords : null;
        }

        @Override
        public boolean hasAttribute(CCRenderState.VertexAttribute<?> attr) {
            return attr == CCRenderState.sideAttrib || attr == CCRenderState.lightCoordAttrib;
        }

        @Override
        public void prepareVertex() {
            CCRenderState.side = CCRenderState.vertexIndex / 4;
        }
    }

    public static FullBlock fullBlock = new FullBlock();
    private static final BlockFace FACE = new BlockFace();

    /** Draws the sides of the unit block; a side whose bit is set in the mask is left out. */
    public static void renderFullBlock(int sideMask) {
        CCRenderState.setModel(fullBlock);
        renderFaces(sideMask);
    }

    /** Draws the sides (four vertices each) of the model that is set; a side whose bit is set in the mask is left out. */
    public static void renderFaces(int sideMask) {
        for (int s = 0; s < 6; s++) {
            if ((sideMask & 1 << s) != 0) continue;
            CCRenderState.setVertexRange(s * 4, s * 4 + 4);
            CCRenderState.render();
        }
    }

    /** Draws the sides of the cuboid; a side whose bit is set in the mask is left out. */
    public static void renderCuboid(Cuboid6 bounds, int sideMask) {
        if ((sideMask & 63) == 63) return;
        CCRenderState.setModel(FACE);
        for (int s = 0; s < 6; s++) {
            if ((sideMask & 1 << s) != 0) continue;
            FACE.loadCuboidFace(bounds, s);
            CCRenderState.render();
        }
    }
}
