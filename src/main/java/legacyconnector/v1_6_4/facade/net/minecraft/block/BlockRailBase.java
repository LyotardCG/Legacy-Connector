package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 shim's {@code BlockRailBase} for 1.4.7 mods (their {@code BlockRail} was the base of every rail). See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BlockRailBase {
    private BlockRailBase() {}

    /** Forge 1.4.7: whether the rail keeps a powered state in bit 3 of its metadata, so it cannot curve. */
    public static boolean hasPowerBit(legacyconnector.v1_7_10.net.minecraft.block.BlockRailBase self, legacyconnector.v1_7_10.net.minecraft.world.World world,
            int x, int y, int z) {
        return self.isPowered();
    }
}
