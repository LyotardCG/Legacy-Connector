package legacyconnector.v1_6_4.facade.forestry.api.genetics;

import legacyconnector.v1_7_10.forestry.api.genetics.IChromosomeType;

/** Facade of the bridged Forestry API's {@code IGenome} for 1.4.7 and 1.5.2 mods, which named a chromosome by its number. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IGenome {
    private IGenome() {}

    public static legacyconnector.v1_7_10.forestry.api.genetics.IAllele getActiveAllele(legacyconnector.v1_7_10.forestry.api.genetics.IGenome self, int chromosome) {
        return self.getActiveAllele(chromosome(self, chromosome));
    }

    public static legacyconnector.v1_7_10.forestry.api.genetics.IAllele getInactiveAllele(legacyconnector.v1_7_10.forestry.api.genetics.IGenome self, int chromosome) {
        return self.getInactiveAllele(chromosome(self, chromosome));
    }

    /** The chromosome of that ordinal in the genome's own kind (a mod passes {@code EnumBeeChromosome.SPEED.ordinal()}). */
    static IChromosomeType chromosome(legacyconnector.v1_7_10.forestry.api.genetics.IGenome genome, int ordinal) {
        if (genome instanceof legacyconnector.v1_7_10.forestry.api.apiculture.IBeeGenome) return legacyconnector.v1_7_10.forestry.api.apiculture.EnumBeeChromosome.VALUES[ordinal];
        if (genome instanceof legacyconnector.v1_7_10.forestry.api.arboriculture.ITreeGenome) return legacyconnector.v1_7_10.forestry.api.arboriculture.EnumTreeChromosome.VALUES[ordinal];
        for (IChromosomeType type : genome.getSpeciesRoot().getKaryotype()) if (type.ordinal() == ordinal) return type;
        throw new ArrayIndexOutOfBoundsException(ordinal);
    }
}
