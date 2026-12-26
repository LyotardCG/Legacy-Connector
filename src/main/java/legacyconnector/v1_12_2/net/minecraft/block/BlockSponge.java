package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/** 1.12.2 sponge: dry or wet (metadata 1). Soaking up water is the modern sponge's. */
public class BlockSponge extends Block {
    public static final PropertyBool WET = PropertyBool.create("wet");

    protected BlockSponge() {
        super(Material.SPONGE);
        setDefaultState(blockState.getBaseState().withProperty(WET, false));
        setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    @Override
    public String getLocalizedName() {
        return legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal(getTranslationKey() + ".dry.name");
    }

    @Override
    public int damageDropped(IBlockState state) {
        return state.getValue(WET) ? 1 : 0;
    }

    @Override
    public void getSubBlocks(CreativeTabs itemIn, NonNullList<ItemStack> items) {
        items.add(new ItemStack(this, 1, 0));
        items.add(new ItemStack(this, 1, 1));
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(WET, (meta & 1) == 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(WET) ? 1 : 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, WET);
    }

    /** A wet sponge drips from its free sides. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState stateIn, legacyconnector.v1_12_2.net.minecraft.world.World worldIn,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, java.util.Random rand) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        if (!stateIn.getValue(WET)) return;
        var side = legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.random(rand);
        if (side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP || worldIn.getBlockState(pos.offset(side)).isTopSolid()) return;
        double px = pos.getX();
        double py = pos.getY();
        double pz = pos.getZ();
        if (side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.DOWN) {
            py -= 0.05D;
            px += rand.nextDouble();
            pz += rand.nextDouble();
        } else {
            py += rand.nextDouble() * 0.8D;
            if (side.getAxis() == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.Axis.X) {
                pz += rand.nextDouble();
                px += side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.EAST ? 1.1D : 0.05D;
            } else {
                px += rand.nextDouble();
                pz += side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.SOUTH ? 1.1D : 0.05D;
            }
        }
        worldIn.spawnParticle(legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.DRIP_WATER, px, py, pz, 0.0D, 0.0D, 0.0D);
    }
}
