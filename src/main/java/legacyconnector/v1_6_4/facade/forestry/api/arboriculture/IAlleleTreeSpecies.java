package legacyconnector.v1_6_4.facade.forestry.api.arboriculture;

import legacyconnector.v1_7_10.forestry.api.arboriculture.EnumTreeChromosome;
import legacyconnector.v1_7_10.forestry.api.genetics.IAllele;
import legacyconnector.v1_7_10.forestry.api.genetics.IAlleleInteger;
import org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods;

/** Facade of the bridged Forestry API's {@code IAlleleTreeSpecies} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IAlleleTreeSpecies {
    private IAlleleTreeSpecies() {}

    /** The trunk's width was the species' own; in 1.7.10 it is a chromosome, so the species' own value is its template's. 1 (the old default) without one. */
    public static int getGirth(legacyconnector.v1_7_10.forestry.api.arboriculture.IAlleleTreeSpecies self) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "getGirth");
        if (own != null) return (Integer) OwnLegacyMethods.invoke(own, self);
        IAllele[] template = self.getRoot() == null ? null : self.getRoot().getTemplate(self.getUID());
        int girth = EnumTreeChromosome.GIRTH.ordinal();
        return template != null && template.length > girth && template[girth] instanceof IAlleleInteger width ? width.getValue() : 1;
    }
}
