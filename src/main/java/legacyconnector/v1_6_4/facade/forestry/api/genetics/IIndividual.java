package legacyconnector.v1_6_4.facade.forestry.api.genetics;

/** Facade of the bridged Forestry API's {@code IIndividual} for 1.4.7 and 1.5.2 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IIndividual {
    private IIndividual() {}

    /** 1.5.2: the chromosome by its number. */
    public static boolean isPureBred(legacyconnector.v1_7_10.forestry.api.genetics.IIndividual self, int chromosome) {
        return self.isPureBred(IGenome.chromosome(self.getGenome(), chromosome));
    }

    /** 1.4.7 {@code IBee.isPureBred(EnumBeeChromosome)}. */
    public static boolean isPureBred(legacyconnector.v1_7_10.forestry.api.genetics.IIndividual self, legacyconnector.v1_7_10.forestry.api.apiculture.EnumBeeChromosome chromosome) {
        return self.isPureBred((legacyconnector.v1_7_10.forestry.api.genetics.IChromosomeType) chromosome);
    }
}
