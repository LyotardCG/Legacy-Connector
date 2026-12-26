package legacyconnector.v1_7_10.net.minecraft.block;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockRedstoneRepeater}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockRedstoneRepeater extends legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneDiode {
    public BlockRedstoneRepeater(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockRedstoneRepeater(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
    }

    protected BlockRedstoneRepeater(boolean p0) {
        super(p0);
    }

    /** How far the movable torch sits from the centre for each delay setting. */
    public static final double[] repeaterTorchOffset = {-0.0625D, 0.0625D, 0.1875D, 0.3125D};
    public static final int[] repeaterState = {1, 2, 3, 4};

    /** Whether a powered repeater or comparator facing into the side locks this repeater. */
    public boolean func_149910_g(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int meta) {
        int dir = getDirection(meta);
        return switch (dir) {
            case 0, 2 -> mcc$sidePower(world, x - 1, y, z, 4) > 0 || mcc$sidePower(world, x + 1, y, z, 5) > 0;
            case 1, 3 -> mcc$sidePower(world, x, y, z + 1, 3) > 0 || mcc$sidePower(world, x, y, z - 1, 2) > 0;
            default -> false;
        };
    }

    private static int mcc$sidePower(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        Block block = world.getBlock(x, y, z);
        boolean diode = block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_repeater || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_repeater
                || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_comparator || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_comparator;
        return diode ? world.isBlockProvidingPowerTo(x, y, z, side) : 0;
    }

    /** Red dust over one of the two torches of a powered repeater. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        if (!isRepeaterPowered) return;
        int meta = world.getBlockMetadata(x, y, z);
        int dir = getDirection(meta);
        double px = x + 0.5F + (random.nextFloat() - 0.5F) * 0.2D;
        double py = y + 0.4F + (random.nextFloat() - 0.5F) * 0.2D;
        double pz = z + 0.5F + (random.nextFloat() - 0.5F) * 0.2D;
        // the fixed torch, or the one that moves with the delay
        double off = random.nextInt(2) == 0 ? -0.3125D : repeaterTorchOffset[(meta & 12) >> 2];
        switch (dir) {
            case 0 -> pz += off;
            case 1 -> px -= off;
            case 2 -> pz -= off;
            case 3 -> px += off;
            default -> { }
        }
        world.spawnParticle("reddust", px, py, pz, 0.0D, 0.0D, 0.0D);
    }
}
