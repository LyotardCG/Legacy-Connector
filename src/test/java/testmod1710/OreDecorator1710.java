package testmod1710;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeDecorator;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenMinable;

/** A mod's decorator that asks for the game's ore pass itself and has its own idea of two of the veins. */
public class OreDecorator1710 extends BiomeDecorator {
    public final List<String> veins = new ArrayList<>();

    public OreDecorator1710() {
        coalGen = vein("coal", Blocks.coal_ore, Blocks.stone);
        ironGen = vein("emerald for iron", Blocks.emerald_ore, Blocks.stone);
        goldGen = vein("gold in sand", Blocks.gold_ore, Blocks.sandstone);
        dirtGen = gravelGen = redstoneGen = diamondGen = lapisGen = null;
    }

    private WorldGenMinable vein(String name, Block ore, Block in) {
        return new WorldGenMinable(ore, 8, in) {
            @Override
            public boolean generate(World world, Random rand, int x, int y, int z) {
                return veins.add(name);
            }
        };
    }

    /** The ore pass as a mod copies it, straight to the vein loop. */
    public void copiedPass(int coal) {
        randomGenerator = new Random(1);
        genStandardOre1(coal, coalGen, 0, 128);
    }

    /** The game's pass, then more coal. */
    public void oresAndMore(int coal) {
        ores();
        genStandardOre1(coal, coalGen, 0, 128);
    }

    public void ores() {
        randomGenerator = new Random(1);
        generateOres();
    }
}
