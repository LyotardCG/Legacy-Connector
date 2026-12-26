package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo;

/** The 1.7.10 redstone lamp, for a mod's block built on it. As there, it turns into the game's own lamps; those are the modern block. */
public class BlockRedstoneLight extends Block {
    public BlockRedstoneLight(VanillaInfo info) {
        super(info);
    }

    private boolean field_150171_a;

    public BlockRedstoneLight(boolean lit) {
        super(Material.redstoneLight);
        this.field_150171_a = lit;
        if (lit) setLightLevel(1.0F);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (mcc$vanilla != null) super.onBlockAdded(world, x, y, z);
        else follow(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (mcc$vanilla != null) super.onNeighborBlockChange(world, x, y, z, neighbor);
        else follow(world, x, y, z);
    }

    /** Lit at once when powered, out four ticks after the power went. */
    private void follow(World world, int x, int y, int z) {
        if (world.isRemote) return;
        boolean powered = world.isBlockIndirectlyGettingPowered(x, y, z);
        if (field_150171_a && !powered) world.scheduleBlockUpdate(x, y, z, this, 4);
        else if (!field_150171_a && powered) world.setBlock(x, y, z, Blocks.lit_redstone_lamp, 0, 2);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (mcc$vanilla != null) super.updateTick(world, x, y, z, random);
        else if (!world.isRemote && field_150171_a && !world.isBlockIndirectlyGettingPowered(x, y, z)) world.setBlock(x, y, z, Blocks.redstone_lamp, 0, 2);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : Item.getItemFromBlock(Blocks.redstone_lamp);
    }

    @Override
    public Item getItem(World world, int x, int y, int z) {
        return mcc$vanilla != null ? super.getItem(world, x, y, z) : Item.getItemFromBlock(Blocks.redstone_lamp);
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(Blocks.redstone_lamp);
    }
}
