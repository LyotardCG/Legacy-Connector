package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** The dragon egg, ported from 1.7.10: it falls when nothing holds it and jumps up to 15 blocks away when it is touched. */
public class BlockDragonEgg extends Block {
    public BlockDragonEgg(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockDragonEgg() {
        super(Material.dragonEgg);
        setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 1.0F, 0.9375F);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (mcc$vanilla != null) super.onBlockAdded(world, x, y, z);
        else world.scheduleBlockUpdate(x, y, z, this, tickRate(world));
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (mcc$vanilla != null) super.onNeighborBlockChange(world, x, y, z, neighbor);
        else world.scheduleBlockUpdate(x, y, z, this, tickRate(world));
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (mcc$vanilla != null) super.updateTick(world, x, y, z, random);
        else if (!world.isRemote) BlockFalling.mcc$tryToFall(this, world, x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if (mcc$vanilla != null) return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        mcc$teleport(world, x, y, z);
        return true;
    }

    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        if (mcc$vanilla != null) super.onBlockClicked(world, x, y, z, player);
        else mcc$teleport(world, x, y, z);
    }

    /** {@code func_150019_m}: jumps to free air nearby (the first of at most 1000 tries); the client shows the way. */
    private void mcc$teleport(World world, int x, int y, int z) {
        if (world.getBlock(x, y, z) != this) return;
        for (int i = 0; i < 1000; i++) {
            int toX = x + world.rand.nextInt(16) - world.rand.nextInt(16);
            int toY = y + world.rand.nextInt(8) - world.rand.nextInt(8);
            int toZ = z + world.rand.nextInt(16) - world.rand.nextInt(16);
            if (world.getBlock(toX, toY, toZ).getMaterial() != Material.air) continue;
            if (!world.isRemote) {
                world.setBlock(toX, toY, toZ, this, world.getBlockMetadata(x, y, z), 2);
                world.setBlockToAir(x, y, z);
                return;
            }
            for (int j = 0; j < 128; j++) {
                double part = world.rand.nextDouble();
                float vx = (world.rand.nextFloat() - 0.5F) * 0.2F;
                float vy = (world.rand.nextFloat() - 0.5F) * 0.2F;
                float vz = (world.rand.nextFloat() - 0.5F) * 0.2F;
                double px = toX + (x - toX) * part + (world.rand.nextDouble() - 0.5D) + 0.5D;
                double py = toY + (y - toY) * part + world.rand.nextDouble() - 0.5D;
                double pz = toZ + (z - toZ) * part + (world.rand.nextDouble() - 0.5D) + 0.5D;
                world.spawnParticle("portal", px, py, pz, vx, vy, vz);
            }
            return;
        }
    }

    @Override
    public int tickRate(World world) {
        return 5;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return true;
    }

    @Override
    public int getRenderType() {
        return 27;
    }

    /** No item of its own to pick, as in 1.7.10. */
    @Override
    public Item getItem(World world, int x, int y, int z) {
        return mcc$vanilla != null ? super.getItem(world, x, y, z) : Item.getItemById(0);
    }
}
