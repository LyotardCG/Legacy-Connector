package legacyconnector.v1_7_10.net.minecraft.block;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockBeacon}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockBeacon extends legacyconnector.v1_7_10.net.minecraft.block.BlockContainer {
    public BlockBeacon(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockBeacon(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabMisc);
        setHardness(3.0F);
    }

    public BlockBeacon() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.glass);
    }

    /** A renamed beacon hands its name to the tile entity. */
    @Override
    public void onBlockPlacedBy(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase placer, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, placer, stack);
        if (mcc$vanilla != null || !stack.hasDisplayName()) return;
        ((legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBeacon) world.getTileEntity(x, y, z)).func_145999_a(stack.getDisplayName());
    }
}
