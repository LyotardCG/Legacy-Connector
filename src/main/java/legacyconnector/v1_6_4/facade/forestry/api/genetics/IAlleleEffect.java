package legacyconnector.v1_6_4.facade.forestry.api.genetics;

/** Facade of the bridged Forestry API's {@code IAlleleEffect} for 1.4.7 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IAlleleEffect {
    private IAlleleEffect() {}

    /** 1.4.7: the effect's name for display (localized); later versions named every allele that way. */
    public static String getIdentifier(legacyconnector.v1_7_10.forestry.api.genetics.IAlleleEffect self) {
        java.lang.reflect.Method own = org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.find(self, "getIdentifier");
        return own != null ? (String) org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods.invoke(own, self) : self.getName();
    }
}
