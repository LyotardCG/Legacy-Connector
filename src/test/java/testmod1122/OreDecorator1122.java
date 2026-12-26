package testmod1122;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeDecorator;
import legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenMinable;

/** A mod's decorator that asks for the game's ore pass itself and has its own idea of two of the veins. */
public class OreDecorator1122 extends BiomeDecorator {
    public final List<String> veins = new ArrayList<>();

    public OreDecorator1122() {
        coalGen = vein("coal", Blocks.COAL_ORE, null);
        ironGen = vein("emerald for iron", Blocks.EMERALD_ORE, null);
        goldGen = vein("gold in sand", Blocks.GOLD_ORE, Blocks.SANDSTONE);
        // the others make nothing: there is no world here
        dirtGen = gravelOreGen = graniteGen = dioriteGen = andesiteGen = redstoneGen = diamondGen = lapisGen = new legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenerator() {
            @Override
            public boolean generate(World world, Random rand, BlockPos pos) {
                return false;
            }
        };
        chunkProviderSettings = new legacyconnector.v1_12_2.net.minecraft.world.gen.ChunkGeneratorSettings.Factory().build();
    }

    private WorldGenMinable vein(String name, Block ore, Block in) {
        return new WorldGenMinable(ore.getDefaultState(), 8, in == null ? null : state -> state.getBlock() == in) {
            @Override
            public boolean generate(World world, Random rand, BlockPos pos) {
                return veins.add(name);
            }
        };
    }

    /** The ore pass as a mod copies it, straight to the vein loops. */
    public void copiedPass(int coal) {
        chunkPos = new BlockPos(0, 0, 0);
        genStandardOre1(null, new Random(1), coal, coalGen, 0, 128);
        genStandardOre1(null, new Random(1), 10, new WorldGenMinable(Blocks.STONE.getDefaultState().withProperty(
                legacyconnector.v1_12_2.net.minecraft.block.BlockStone.VARIANT, legacyconnector.v1_12_2.net.minecraft.block.BlockStone.EnumType.GRANITE), 33) {
            @Override
            public boolean generate(World world, Random rand, BlockPos pos) {
                return veins.add("granite");
            }
        }, 0, 80);
    }

    /** The game's pass, then more coal, as RealmOfVytra's mesa adds gold. */
    public void oresAndMore(int coal) {
        ores();
        genStandardOre1(null, new Random(1), coal, coalGen, 0, 128);
    }

    public void ores() {
        chunkPos = new BlockPos(0, 0, 0);
        generateOres(null, new Random(1));
    }
}
