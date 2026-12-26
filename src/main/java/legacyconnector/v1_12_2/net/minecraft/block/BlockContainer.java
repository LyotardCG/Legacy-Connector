package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A block that has a tile entity. */
public abstract class BlockContainer extends Block implements ITileEntityProvider {
    protected BlockContainer(Material material, legacyconnector.v1_12_2.net.minecraft.block.material.MapColor color) {
        super(material, color);
        this.hasTileEntity = true;
    }

    protected BlockContainer(Material material) {
        super(material);
        this.hasTileEntity = true;
    }

    /** Whether the block on that side keeps this one from being placed (a cactus). */
    protected boolean isInvalidNeighbor(World worldIn, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.util.EnumFacing facing) {
        return worldIn.getBlockState(pos.offset(facing)).getMaterial() == Material.CACTUS;
    }

    /** Whether a cactus touches any horizontal side. */
    protected boolean hasInvalidNeighbor(World worldIn, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        for (var f : legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.Plane.HORIZONTAL) if (isInvalidNeighbor(worldIn, pos, f)) return true;
        return false;
    }

    /** 1.12.2's BlockContainer is INVISIBLE: only the tile entity renderer draws it, the block model (often a placeholder) is not drawn. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType getRenderType(IBlockState state) {
        if (MCC_RENDER18.get(getClass())) return super.getRenderType(state);
        return legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType.INVISIBLE;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    /**
     * 1.12.2's BlockContainer.harvestBlock for a tile entity with a name of its own: the block's item with that name; neither silk touch, the drop list nor
     * a drop event is asked then. Block.harvestBlock calls it: declared here under the old name, every block with a tile entity would count as one
     * that brings its own harvesting.
     */
    void mcc$harvestNamed(World worldIn, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, IBlockState state, TileEntity te, legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        player.addStat(legacyconnector.v1_12_2.net.minecraft.stats.StatList.getBlockStats(this));
        player.addExhaustion(0.005F);
        if (worldIn.isRemote) return;
        int fortune = legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(
                legacyconnector.v1_12_2.net.minecraft.init.Enchantments.FORTUNE, stack);
        var item = getItemDropped(state, worldIn.rand, fortune);
        if (item == legacyconnector.v1_12_2.net.minecraft.init.Items.AIR) return;
        var drop = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(item, quantityDropped(worldIn.rand));
        drop.setStackDisplayName(((legacyconnector.v1_12_2.net.minecraft.world.IWorldNameable) te).getName());
        spawnAsEntity(worldIn, pos, drop);
    }

    /** Whether harvesting names the drop after this tile entity; the game's own blocks keep their name through their loot tables. */
    public boolean mcc$namesDrop(TileEntity te) {
        if (mcc$modern instanceof net.minecraft.world.level.block.Block && !(mcc$modern instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block)) return false;
        return te instanceof legacyconnector.v1_12_2.net.minecraft.world.IWorldNameable named && named.hasCustomName();
    }

    /** Block events go to the tile entity (chest lids, note blocks). */
    @Override
    public boolean eventReceived(IBlockState state, World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, int id, int param) {
        TileEntity te = world.getTileEntity(pos);
        return te != null && te.receiveClientEvent(id, param);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return createNewTileEntity(world, getMetaFromState(state));
    }
}
