package legacyconnector.v1_6_4.facade.forestry.api.arboriculture;

/** Facade of the bridged Forestry API's {@code TreeManager} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class TreeManager {
    private TreeManager() {}

    /** {@code treeInterface}: the tree species root. */
    public static legacyconnector.v1_7_10.forestry.api.arboriculture.ITreeRoot mcc$get$treeInterface() {
        return legacyconnector.v1_7_10.forestry.api.arboriculture.TreeManager.treeRoot;
    }
}
