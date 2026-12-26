package legacyconnector.v1_6_4.facade.forestry.api.genetics;

import org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods;

/** Facade of the bridged Forestry API's {@code IAlleleSpecies} for 1.4.7 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IAlleleSpecies {
    private IAlleleSpecies() {}

    /** The body's row on 1.4.7's icon sheet: 0 for every species that did not ask for another one, and later versions have no such rows. */
    public static int getBodyType(legacyconnector.v1_7_10.forestry.api.genetics.IAlleleSpecies self) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "getBodyType");
        return own != null ? (Integer) OwnLegacyMethods.invoke(own, self) : 0;
    }

    /** 1.5.2 on: {@code getIconColour(0)}. */
    public static int getPrimaryColor(legacyconnector.v1_7_10.forestry.api.genetics.IAlleleSpecies self) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "getPrimaryColor");
        return own != null ? (Integer) OwnLegacyMethods.invoke(own, self) : self.getIconColour(0);
    }

    /** 1.5.2 on: {@code getIconColour(1)}. */
    public static int getSecondaryColor(legacyconnector.v1_7_10.forestry.api.genetics.IAlleleSpecies self) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "getSecondaryColor");
        return own != null ? (Integer) OwnLegacyMethods.invoke(own, self) : self.getIconColour(1);
    }
}
