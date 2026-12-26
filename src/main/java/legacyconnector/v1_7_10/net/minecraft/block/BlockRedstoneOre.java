package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo;

/** The 1.7.10 redstone ore, for a mod's ore built on it: it sparkles when touched, walked on or lit; the game's own is the modern block. */
public class BlockRedstoneOre extends Block {
    public BlockRedstoneOre(VanillaInfo info) {
        super(info);
    }

    private Random rand = new Random();
    private boolean field_150187_a;

    public BlockRedstoneOre(boolean lit) {
        super(Material.rock);
        if (lit) setTickRandomly(true);
        this.field_150187_a = lit;
    }

    @Override
    public int tickRate(World world) {
        return 30;
    }

    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        func_150185_e(world, x, y, z);
        super.onBlockClicked(world, x, y, z, player);
    }

    @Override
    public void onEntityWalking(World world, int x, int y, int z, Entity entity) {
        func_150185_e(world, x, y, z);
        super.onEntityWalking(world, x, y, z, entity);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        func_150185_e(world, x, y, z);
        return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
    }

    /** Touched. The game's own ore lights up in the modern block's code; a mod's only sparkled in 1.7.10 as well. */
    private void func_150185_e(World world, int x, int y, int z) {
        if (mcc$vanilla == null) func_150186_m(world, x, y, z);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : Items.redstone;
    }

    @Override
    public int quantityDroppedWithBonus(int fortune, Random random) {
        return quantityDropped(random) + random.nextInt(fortune + 1);
    }

    @Override
    public int quantityDropped(Random random) {
        return 4 + random.nextInt(2);
    }

    @Override
    public int getExpDrop(IBlockAccess world, int metadata, int fortune) {
        return getItemDropped(metadata, rand, fortune) != Item.getItemFromBlock(this) ? 1 + rand.nextInt(5) : 0;
    }

    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (mcc$vanilla != null) super.randomDisplayTick(world, x, y, z, random);
        else if (field_150187_a) func_150186_m(world, x, y, z);
    }

    /** Red dust just outside each open side. */
    private void func_150186_m(World world, int x, int y, int z) {
        Random random = world.rand;
        double out = 0.0625D;
        for (int side = 0; side < 6; ++side) {
            double px = x + random.nextFloat(), py = y + random.nextFloat(), pz = z + random.nextFloat();
            if (side == 0 && !world.getBlock(x, y + 1, z).isOpaqueCube()) py = y + 1 + out;
            if (side == 1 && !world.getBlock(x, y - 1, z).isOpaqueCube()) py = y - out;
            if (side == 2 && !world.getBlock(x, y, z + 1).isOpaqueCube()) pz = z + 1 + out;
            if (side == 3 && !world.getBlock(x, y, z - 1).isOpaqueCube()) pz = z - out;
            if (side == 4 && !world.getBlock(x + 1, y, z).isOpaqueCube()) px = x + 1 + out;
            if (side == 5 && !world.getBlock(x - 1, y, z).isOpaqueCube()) px = x - out;
            if (px < x || px > x + 1 || py < 0.0D || py > y + 1 || pz < z || pz > z + 1) world.spawnParticle("reddust", px, py, pz, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(Blocks.redstone_ore);
    }
}
