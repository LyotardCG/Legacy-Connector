package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.ArrayList;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo;

/** The 1.7.10 nether wart, for a mod's crop built on it: four stages on soul sand; the game's own is the modern block. */
public class BlockNetherWart extends BlockBush {
    public BlockNetherWart(VanillaInfo info) {
        super(info);
    }

    private IIcon[] field_149883_a;

    protected BlockNetherWart() {
        setTickRandomly(true);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.25F, 1.0F);
        setCreativeTab(null);
    }

    @Override
    protected boolean canPlaceBlockOn(Block block) {
        return block == Blocks.soul_sand;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        int meta = world.getBlockMetadata(x, y, z);
        if (meta < 3 && random.nextInt(10) == 0) world.setBlockMetadataWithNotify(x, y, z, meta + 1, 2);
        super.updateTick(world, x, y, z, random);
    }

    @Override
    public IIcon getIcon(int side, int meta) {
        if (mcc$vanilla != null || field_149883_a == null) return super.getIcon(side, meta);
        return field_149883_a[meta >= 3 ? 2 : meta > 0 ? 1 : 0];
    }

    @Override
    public void registerBlockIcons(IIconRegister register) {
        if (mcc$vanilla != null) {
            super.registerBlockIcons(register);
            return;
        }
        field_149883_a = new IIcon[3];
        for (int i = 0; i < field_149883_a.length; i++) field_149883_a[i] = register.registerIcon(getTextureName() + "_stage_" + i);
    }

    @Override
    public int getRenderType() {
        return 6;
    }

    /** Nothing: the drops are {@link #getDrops}'. */
    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public Item getItem(World world, int x, int y, int z) {
        return Items.nether_wart;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int metadata, int fortune) {
        if (mcc$vanilla != null) return super.getDrops(world, x, y, z, metadata, fortune);
        ArrayList<ItemStack> drops = new ArrayList<>();
        int count = 1;
        if (metadata >= 3) count = 2 + world.rand.nextInt(3) + (fortune > 0 ? world.rand.nextInt(fortune + 1) : 0);
        for (int i = 0; i < count; i++) drops.add(new ItemStack(Items.nether_wart));
        return drops;
    }
}
