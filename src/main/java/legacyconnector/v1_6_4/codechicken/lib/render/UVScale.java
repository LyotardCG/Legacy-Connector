package legacyconnector.v1_6_4.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;

/** The 1.6.4 library's class: the 1.7.10 one that also is an {@link IUVTransformation}. */
public class UVScale extends legacyconnector.v1_7_10.codechicken.lib.render.uv.UVScale implements IUVTransformation {
    public UVScale(double u, double v) {
        super(u, v);
    }

    public UVScale(double scale) {
        super(scale);
    }

    @Override
    public void transform(UV uv) {
        super.apply(uv);
    }

    @Override
    public void apply(UV uv) {
        transform(uv);
    }
}
