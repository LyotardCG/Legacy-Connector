package legacyconnector.v1_6_4.facade.codechicken.lib.lighting;

import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;

/**
 * Facade of the 1.7.10 shim's {@code LC} for 1.6.4 mods: the library's 1.6.4 build had static factories where the 1.7.10 one fills an instance.
 * See {@code Hierarchy.facadeOf}. Never instantiated.
 */
public final class LC {
    private LC() {}

    public static legacyconnector.v1_7_10.codechicken.lib.lighting.LC mcc$legacy$compute(Vector3 vec, Vector3 normal) {
        return new legacyconnector.v1_7_10.codechicken.lib.lighting.LC().compute(vec, normal);
    }

    public static legacyconnector.v1_7_10.codechicken.lib.lighting.LC mcc$legacy$compute(Vector3 vec, int side) {
        return new legacyconnector.v1_7_10.codechicken.lib.lighting.LC().compute(vec, side);
    }

    public static legacyconnector.v1_7_10.codechicken.lib.lighting.LC mcc$legacy$computeO(Vector3 vec, int side) {
        return new legacyconnector.v1_7_10.codechicken.lib.lighting.LC().computeO(vec, side);
    }
}
