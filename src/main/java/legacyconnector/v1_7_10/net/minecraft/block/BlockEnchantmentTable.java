package legacyconnector.v1_7_10.net.minecraft.block;

/** The enchanting table block; custom tables subclass it (their tile entity and GUI are the mod's own). */
public class BlockEnchantmentTable extends BlockContainer {
    public BlockEnchantmentTable(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockEnchantmentTable(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
    }

    public BlockEnchantmentTable() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.75F, 1.0F);
        setLightOpacity(0);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabDecorations);
    }

    /** Letters fly in from the bookshelves two blocks away, unless something stands between. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        for (int sx = x - 2; sx <= x + 2; ++sx) {
            for (int sz = z - 2; sz <= z + 2; ++sz) {
                if (sx > x - 2 && sx < x + 2 && sz == z - 1) sz = z + 2;
                if (random.nextInt(16) != 0) continue;
                for (int sy = y; sy <= y + 1; ++sy) {
                    if (world.getBlock(sx, sy, sz) != legacyconnector.v1_7_10.net.minecraft.init.Blocks.bookshelf) continue;
                    if (!world.isAirBlock((sx - x) / 2 + x, sy, (sz - z) / 2 + z)) break;
                    world.spawnParticle("enchantmenttable", x + 0.5D, y + 2.0D, z + 0.5D, sx - x + random.nextFloat() - 0.5D, sy - y - random.nextFloat() - 1.0F,
                            sz - z + random.nextFloat() - 0.5D);
                }
            }
        }
    }
}
