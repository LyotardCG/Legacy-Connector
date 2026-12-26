package legacyconnector.v1_6_4.facade.net.minecraft.block;

/** Facade of the 1.7.10 shim's {@code BlockTripWire} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class BlockTripWire {
    private BlockTripWire() {}

    /** Whether the wire connects towards the direction (1.7.10: {@code func_150139_a}). */
    public static boolean func_72148_a(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int meta, int direction) {
        return legacyconnector.v1_7_10.net.minecraft.block.BlockTripWire.func_150139_a(world, x, y, z, meta, direction);
    }
}
