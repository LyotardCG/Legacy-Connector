package legacyconnector.v1_7_10.codechicken.lib.render.uv;

import legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState;
import legacyconnector.v1_7_10.codechicken.lib.vec.ITransformation;

/** A transformation of texture coordinates; in a render pipeline, of those of the vertices. */
public abstract class UVTransformation extends ITransformation<UV, UVTransformation> implements CCRenderState.IVertexOperation {
    public static final int operationIndex = CCRenderState.registerOperation();

    public UVTransformation at(UV point) {
        return new UVTransformationList(new UVTranslation(-point.u, -point.v), this, new UVTranslation(point.u, point.v));
    }

    public UVTransformationList with(UVTransformation t) {
        return new UVTransformationList(this, t);
    }

    public UVTransformation merge(UVTransformation next) {
        return null;
    }

    @Override
    public boolean load() {
        return !isRedundant();
    }

    @Override
    public void operate() {
        apply(CCRenderState.vert.uv);
    }

    @Override
    public int operationID() {
        return operationIndex;
    }
}
