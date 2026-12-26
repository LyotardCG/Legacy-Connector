package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/** A plain ore block (and the base of mods' ores). */
public class BlockOre extends Block {
    public BlockOre(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockOre() {
        super(Material.rock);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabBlock);
    }

    private Random rand = new Random();

    @Override
    public int quantityDropped(Random random) {
        return this == Blocks.lapis_ore ? 4 + random.nextInt(5) : 1;
    }

    /** Fortune multiplies what an ore gives, a mod's ore built on this one as well, unless it drops itself. */
    @Override
    public int quantityDroppedWithBonus(int fortune, Random random) {
        if (fortune <= 0 || Item.getItemFromBlock(this) == getItemDropped(0, random, fortune)) return quantityDropped(random);
        int times = Math.max(0, random.nextInt(fortune + 2) - 1);
        return quantityDropped(random) * (times + 1);
    }

    /** The experience of the game's own ores; a mod's ore that says nothing gives none. */
    @Override
    public int getExpDrop(IBlockAccess world, int metadata, int fortune) {
        if (getItemDropped(metadata, rand, fortune) == Item.getItemFromBlock(this)) return 0;
        if (this == Blocks.coal_ore) return MathHelper.getRandomIntegerInRange(rand, 0, 2);
        if (this == Blocks.diamond_ore || this == Blocks.emerald_ore) return MathHelper.getRandomIntegerInRange(rand, 3, 7);
        if (this == Blocks.lapis_ore || this == Blocks.quartz_ore) return MathHelper.getRandomIntegerInRange(rand, 2, 5);
        return 0;
    }
}
