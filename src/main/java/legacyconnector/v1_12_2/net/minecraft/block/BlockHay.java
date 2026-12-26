package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122;

/** 1.12.2's hay bale: a fall onto it hurts a fifth as much. */
public class BlockHay extends BlockRotatedPillar {
    public BlockHay() {
        super(Material.GRASS, MapColor.YELLOW);
        setDefaultState(blockState.getBaseState().withProperty(AXIS, EnumFacing.Axis.Y));
        setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    @Override
    public void onFallenUpon(World worldIn, BlockPos pos, Entity entityIn, float fallDistance) {
        if (VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        entityIn.fall(fallDistance, 0.2F);
    }
}
