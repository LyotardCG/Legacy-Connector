package legacyconnector.v1_6_4.facade.codechicken.lib.render;

import legacyconnector.v1_6_4.codechicken.lib.render.IUVTransformation;

/** Facade of the 1.7.10 shim's {@code Vertex5} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class Vertex5 {
    private Vertex5() {}

    public static legacyconnector.v1_7_10.codechicken.lib.render.Vertex5 apply(legacyconnector.v1_7_10.codechicken.lib.render.Vertex5 self, IUVTransformation t) {
        t.transform(self.uv);
        return self;
    }
}
