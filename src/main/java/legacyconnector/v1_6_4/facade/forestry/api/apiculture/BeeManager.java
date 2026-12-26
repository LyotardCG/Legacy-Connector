package legacyconnector.v1_6_4.facade.forestry.api.apiculture;

/** Facade of the bridged Forestry API's {@code BeeManager} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BeeManager {
    private BeeManager() {}

    /** {@code beeInterface}: the bee species root. */
    public static legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot mcc$get$beeInterface() {
        return legacyconnector.v1_7_10.forestry.api.apiculture.BeeManager.beeRoot;
    }

    /** 1.4.7 {@code breedingManager} (templates, mutations, trackers, beekeeping modes): 1.5.2 moved all of it to the bee species root. */
    public static legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot mcc$get$breedingManager() {
        return legacyconnector.v1_7_10.forestry.api.apiculture.BeeManager.beeRoot;
    }
}
