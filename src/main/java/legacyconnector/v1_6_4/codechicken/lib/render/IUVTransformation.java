package legacyconnector.v1_6_4.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;

/** CodeChickenLib for 1.6.4: a change of texture coordinates (an interface then; 1.7.10 has the class {@code render.uv.UVTransformation}). */
public interface IUVTransformation {
    void transform(UV uv);
}
