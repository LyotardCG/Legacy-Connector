package legacyconnector.v1_6_4.facade.codechicken.lib.lighting;

import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;

/** Facade of the bridged CodeChickenLib {@code LC} for 1.6.4 mods, where {@code computeO} was static (it made the coordinate). See {@code Hierarchy.facadeOf}. */
public final class LC {
    private LC() {}

    public static legacyconnector.v1_7_10.codechicken.lib.lighting.LC computeO(Vector3 vec, int side) {
        return new legacyconnector.v1_7_10.codechicken.lib.lighting.LC().computeO(vec, side);
    }
}
