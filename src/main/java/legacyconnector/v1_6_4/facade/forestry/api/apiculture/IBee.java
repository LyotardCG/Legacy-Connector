package legacyconnector.v1_6_4.facade.forestry.api.apiculture;

/** Facade of the bridged Forestry API's {@code IBee} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IBee {
    private IBee() {}

    /**
     * Whether the queen mated a drone of the other origin (one of the two natural, the other bred). Later versions do not tell: a bee that was
     * mated or read through this layer remembers it, any other bee answers false (the value of an unmated bee).
     */
    public static boolean isIrregularMating(legacyconnector.v1_7_10.forestry.api.apiculture.IBee self) {
        java.lang.reflect.Method own = org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "isIrregularMating");
        return own != null && (Boolean) org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self);
    }
}
