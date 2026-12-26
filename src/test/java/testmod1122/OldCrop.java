package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.BlockCrops;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import org.kylebeep.legacyconnector.v1_11_2.bridge.Redirects1112;

/** A crop of a 1.11.2 mod as the loader leaves it: the old hook with its redirected {@code super} call, and the bridge from 1.12's. */
public class OldCrop extends BlockCrops {
    @Override
    public List<ItemStack> getDrops(IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        List<ItemStack> drops = new ArrayList<>(Redirects1112.superDrops(this, world, pos, state, fortune));
        drops.add(new ItemStack(Items.STICK));
        return drops;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        drops.addAll(getDrops(world, pos, state, fortune));
    }

    /** A plant with the game's subtypes and one more. */
    public static class Grass extends legacyconnector.v1_12_2.net.minecraft.block.BlockTallGrass {
        @Override
        public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> list) {
            Redirects1112.superSubBlocks(this, null, tab, list);
            list.add(new ItemStack(this, 1, 7));
        }
    }
}
