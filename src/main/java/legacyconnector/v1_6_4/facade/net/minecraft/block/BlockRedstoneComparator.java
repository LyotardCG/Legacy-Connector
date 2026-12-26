package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 shim's {@code BlockRedstoneComparator} for 1.5.2 and 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BlockRedstoneComparator {
    private BlockRedstoneComparator() {}

    /** Whether the comparator subtracts (1.7.10: {@code func_149969_d}). */
    public static boolean func_94490_c(legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneComparator self, int meta) {
        return self.func_149969_d(meta);
    }
}
