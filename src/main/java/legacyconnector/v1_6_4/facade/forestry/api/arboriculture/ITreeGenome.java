package legacyconnector.v1_6_4.facade.forestry.api.arboriculture;

/** Facade of the bridged Forestry API's {@code ITreeGenome} for 1.4.7 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ITreeGenome {
    private ITreeGenome() {}

    public static legacyconnector.v1_7_10.forestry.api.arboriculture.IAlleleTreeSpecies getPrimaryAsTree(legacyconnector.v1_7_10.forestry.api.arboriculture.ITreeGenome self) {
        return self.getPrimary();
    }

    public static legacyconnector.v1_7_10.forestry.api.arboriculture.IAlleleTreeSpecies getSecondaryAsTree(legacyconnector.v1_7_10.forestry.api.arboriculture.ITreeGenome self) {
        return self.getSecondary();
    }
}
