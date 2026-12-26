package legacyconnector.v1_6_4.facade.forestry.api.arboriculture;

/** Facade of the bridged Forestry API's {@code ITreeRoot} for 1.4.7 and 1.5.2 mods (1.4.7: {@code ITreeInterface}). See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ITreeRoot {
    private ITreeRoot() {}

    public static boolean isGermling(legacyconnector.v1_7_10.forestry.api.arboriculture.ITreeRoot self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return self.isMember(stack);
    }

    public static legacyconnector.v1_7_10.forestry.api.arboriculture.ITree getTree(legacyconnector.v1_7_10.forestry.api.arboriculture.ITreeRoot self,
            legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return self.getMember(stack);
    }
}
