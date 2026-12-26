package legacyconnector.v1_7_10.net.minecraft.block;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockRedstoneWire}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockRedstoneWire extends legacyconnector.v1_7_10.net.minecraft.block.Block {
    /**
     * Vanilla's first declared field ({@code field_150181_a}, 1.5.2 {@code wiresProvidePower}); RedLogic reads it as {@code getDeclaredFields()[0]} and asserts its
     * type. Keep it first.
     */
    private boolean wiresProvidePower = true;

    public BlockRedstoneWire(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockRedstoneWire(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
    }

    public BlockRedstoneWire() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.circuits);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F);
    }

    public legacyconnector.v1_7_10.net.minecraft.util.IIcon redstoneCrossIcon, redstoneLineIcon, redstoneCrossOverlayIcon, redstoneLineOverlayIcon;

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        redstoneCrossIcon = register.registerIcon(getTextureName() + "_cross");
        redstoneLineIcon = register.registerIcon(getTextureName() + "_line");
        redstoneCrossOverlayIcon = register.registerIcon(getTextureName() + "_cross_overlay");
        redstoneLineOverlayIcon = register.registerIcon(getTextureName() + "_line_overlay");
        blockIcon = redstoneCrossIcon;
    }

    /** The wire's icons by part ("cross", "line", "cross_overlay", "line_overlay"), from the vanilla wire. */
    public static legacyconnector.v1_7_10.net.minecraft.util.IIcon getRedstoneWireIcon(String part) {
        BlockRedstoneWire wire = legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_wire;
        legacyconnector.v1_7_10.net.minecraft.util.IIcon icon = switch (part) {
            case "cross" -> wire.redstoneCrossIcon;
            case "line" -> wire.redstoneLineIcon;
            case "cross_overlay" -> wire.redstoneCrossOverlayIcon;
            case "line_overlay" -> wire.redstoneLineOverlayIcon;
            default -> null;
        };
        if (icon != null) return icon;
        return switch (part) {
            case "cross", "line", "cross_overlay", "line_overlay" -> mcc$vanillaIcon("redstone_dust_" + part);
            default -> null;
        };
    }

    /** MCP name of {@link #isPowerProviderOrWire}. */
    public static boolean func_150176_g(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int direction) {
        return isPowerProviderOrWire(world, x, y, z, direction);
    }

    /** Whether the wire at a neighbour position connects to it: wire, a diode facing the wire, or any power source. */
    public static boolean isPowerProviderOrWire(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int direction) {
        Block block = world.getBlock(x, y, z);
        if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_wire) return true;
        if (block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.unpowered_repeater || block == legacyconnector.v1_7_10.net.minecraft.init.Blocks.powered_repeater) {
            int meta = world.getBlockMetadata(x, y, z);
            return direction == (meta & 3) || direction == legacyconnector.v1_7_10.net.minecraft.util.Direction.rotateOpposite[meta & 3];
        }
        return block.canProvidePower() && direction != -1;
    }

    /** Dust in the colour of the wire while it carries power. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        int power = world.getBlockMetadata(x, y, z);
        if (power <= 0) return;
        double px = x + 0.5D + (random.nextFloat() - 0.5D) * 0.2D;
        double py = y + 0.0625F;
        double pz = z + 0.5D + (random.nextFloat() - 0.5D) * 0.2D;
        float f = power / 15.0F;
        float red = f * 0.6F + 0.4F;
        float green = Math.max(0.0F, f * f * 0.7F - 0.5F);
        float blue = Math.max(0.0F, f * f * 0.6F - 0.7F);
        world.spawnParticle("reddust", px, py, pz, red, green, blue);
    }
}
