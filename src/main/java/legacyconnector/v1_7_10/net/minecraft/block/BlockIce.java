package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.EnumSkyBlock;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Ice: slippery, melts to water beside a light and when mined, drops itself to silk touch only. Vanilla ice itself is the modern block. */
public class BlockIce extends BlockBreakable {
    public BlockIce(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockIce() {
        super("ice", Material.ice, false);
        this.slipperiness = 0.98F;
        setTickRandomly(true);
        setCreativeTab(CreativeTabs.tabBlock);
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    /** 1.7.10 asked for the opposite face here. */
    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return super.shouldSideBeRendered(world, x, y, z, mcc$vanilla != null ? side : 1 - side);
    }

    /** Broken without Silk Touch it leaves water when something is below it (nothing where water boils away). */
    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        if (mcc$vanilla != null) {
            super.harvestBlock(world, player, x, y, z, meta);
            return;
        }
        mcc$countHarvest(player, meta);
        if (mcc$harvestSilk(world, player, x, y, z, meta)) return;
        if (World.mcc$get$provider(world).isHellWorld) {
            world.setBlockToAir(x, y, z);
            return;
        }
        mcc$harvestDrops(world, player, x, y, z, meta);
        Material below = world.getBlock(x, y - 1, z).getMaterial();
        if (below.blocksMovement() || below.isLiquid()) world.setBlock(x, y, z, Blocks.flowing_water);
    }

    @Override
    public int quantityDropped(Random random) {
        return mcc$vanilla != null ? super.quantityDropped(random) : 0;
    }

    /** Melts where the block light is above 11 less its own opacity. */
    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (mcc$vanilla != null) {
            super.updateTick(world, x, y, z, random);
            return;
        }
        if (world.getSavedLightValue(EnumSkyBlock.Block, x, y, z) <= 11 - getLightOpacity()) return;
        if (World.mcc$get$provider(world).isHellWorld) {
            world.setBlockToAir(x, y, z);
            return;
        }
        dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
        world.setBlock(x, y, z, Blocks.water);
    }

    @Override
    public int getMobilityFlag() {
        return mcc$vanilla != null ? super.getMobilityFlag() : 0;
    }
}
