package legacyconnector.v1_6_4.facade.forestry.api.apiculture;

/**
 * Facade of the 1.7.10 Forestry API's {@code IBeeGenome} for 1.4.7 mods (see {@code Hierarchy.facadeOf}): that version's {@code getPrimaryAsBee} and
 * {@code getSecondaryAsBee} are {@code getPrimary} and {@code getSecondary} since Forestry for 1.5.2 (same result type, and the bee genome's
 * implementation is the same: the active and the inactive species allele). Never instantiated.
 */
public final class IBeeGenome {
    private IBeeGenome() {}

    public static legacyconnector.v1_7_10.forestry.api.apiculture.IAlleleBeeSpecies getPrimaryAsBee(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeGenome self) {
        java.lang.reflect.Method own = org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "getPrimaryAsBee");
        if (own != null) return (legacyconnector.v1_7_10.forestry.api.apiculture.IAlleleBeeSpecies) org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self);
        return self.getPrimary();
    }

    public static legacyconnector.v1_7_10.forestry.api.apiculture.IAlleleBeeSpecies getSecondaryAsBee(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeGenome self) {
        java.lang.reflect.Method own = org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "getSecondaryAsBee");
        if (own != null) return (legacyconnector.v1_7_10.forestry.api.apiculture.IAlleleBeeSpecies) org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self);
        return self.getSecondary();
    }
}
