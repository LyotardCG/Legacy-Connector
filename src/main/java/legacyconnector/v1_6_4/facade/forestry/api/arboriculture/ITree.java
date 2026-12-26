package legacyconnector.v1_6_4.facade.forestry.api.arboriculture;

/** Facade of the bridged Forestry API's {@code ITree} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ITree {
    private ITree() {}

    /** Before 1.7.10 the saplings of a tree did not ask who owns it (the owner only chooses whose discovered mutations count): no owner. */
    public static legacyconnector.v1_7_10.forestry.api.arboriculture.ITree[] getSaplings(legacyconnector.v1_7_10.forestry.api.arboriculture.ITree self,
            legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, float modifier) {
        return self.getSaplings(world, null, x, y, z, modifier);
    }
}
