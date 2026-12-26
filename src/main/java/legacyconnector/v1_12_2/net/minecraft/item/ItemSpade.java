package legacyconnector.v1_12_2.net.minecraft.item;

import com.google.common.collect.Sets;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

public class ItemSpade extends ItemTool {
    private static final java.util.Set<legacyconnector.v1_12_2.net.minecraft.block.Block> EFFECTIVE_ON = Sets.newHashSet();

    public ItemSpade(ToolMaterial material) {
        super(1.5F, -3.0F, material, EFFECTIVE_ON);
    }

    /** 1.12.2: a shovel harvests snow layers and snow blocks. */
    @Override
    public boolean canHarvestBlock(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
        var block = state == null ? null : state.getBlock();
        return block != null && (block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.SNOW_LAYER || block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.SNOW);
    }

    /** Flattens grass with nothing above it to a path (1.9 and newer: 1.8.9 had no paths). */
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (org.kylebeep.legacyconnector.util.LegacyCallers.sourceVersion(getClass()).startsWith("1.8")) return super.onItemUse(player, worldIn, pos, hand, facing, hitX, hitY, hitZ);
        ItemStack stack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(pos.offset(facing), facing, stack)) return EnumActionResult.FAIL;
        if (facing == EnumFacing.DOWN || worldIn.getBlockState(pos.up()).getMaterial() != Material.AIR || worldIn.getBlockState(pos).getBlock() != Blocks.GRASS) {
            return EnumActionResult.PASS;
        }
        worldIn.playSound(player, pos, SoundEvents.ITEM_SHOVEL_FLATTEN, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!worldIn.isRemote) {
            worldIn.setBlockState(pos, Blocks.GRASS_PATH.getDefaultState(), 11);
            stack.damageItem(1, player);
        }
        return EnumActionResult.SUCCESS;
    }
}
