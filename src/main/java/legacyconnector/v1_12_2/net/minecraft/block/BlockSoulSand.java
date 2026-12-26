package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122;

/** 1.12.2's soul sand: one sinks in by an eighth and walks at 0.4 of the speed. */
public class BlockSoulSand extends Block {
    protected static final AxisAlignedBB SOUL_SAND_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.875D, 1.0D);

    public BlockSoulSand() {
        super(Material.SAND, MapColor.BROWN);
        setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return SOUL_SAND_AABB;
    }

    @Override
    public void onEntityCollision(World worldIn, BlockPos pos, IBlockState state, Entity entityIn) {
        if (VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        Entity.mcc$set$motionX(entityIn, Entity.mcc$get$motionX(entityIn) * 0.4D);
        Entity.mcc$set$motionZ(entityIn, Entity.mcc$get$motionZ(entityIn) * 0.4D);
    }
}
