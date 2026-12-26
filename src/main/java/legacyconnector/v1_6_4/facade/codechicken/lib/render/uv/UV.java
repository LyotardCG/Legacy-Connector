package legacyconnector.v1_6_4.facade.codechicken.lib.render.uv;

import legacyconnector.v1_6_4.codechicken.lib.render.IUVTransformation;

/** Facade of the 1.7.10 shim's {@code UV} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class UV {
    private UV() {}

    public static legacyconnector.v1_7_10.codechicken.lib.render.uv.UV apply(legacyconnector.v1_7_10.codechicken.lib.render.uv.UV self, IUVTransformation t) {
        t.transform(self);
        return self;
    }

    public static legacyconnector.v1_7_10.codechicken.lib.render.uv.UV mul(legacyconnector.v1_7_10.codechicken.lib.render.uv.UV self, double d) {
        return self.multiply(d);
    }
}
