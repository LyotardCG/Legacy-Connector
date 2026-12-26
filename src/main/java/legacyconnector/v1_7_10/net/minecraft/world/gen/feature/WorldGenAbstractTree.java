package legacyconnector.v1_7_10.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.tags.BlockTags;

/** Base of legacy tree generators. */
public abstract class WorldGenAbstractTree extends WorldGenerator {
    public WorldGenAbstractTree(boolean notify) {
        super(notify);
    }

    /** The blocks 1.7.10's test for room passes: anything of the materials air and leaves, and vanilla's grass, dirt, logs, saplings and vines. */
    protected boolean func_150523_a(Block block) {
        if (block == null || block == Blocks.air) return true;
        if (block.getMaterial() == Material.air || block.getMaterial() == Material.leaves) return true;
        if (block.mcc$vanilla == null) return false;
        var state = org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge.toModern(block, 0);
        return state.isAir() || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS)
                || state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || state.is(net.minecraft.world.level.block.Blocks.DIRT)
                || state.is(net.minecraft.world.level.block.Blocks.COARSE_DIRT) || state.is(net.minecraft.world.level.block.Blocks.PODZOL)
                || state.is(net.minecraft.world.level.block.Blocks.VINE);
    }

    /** Called after a successful generate (vanilla used it for cocoa and vines). */
    public void func_150524_b(World world, Random random, int x, int y, int z) {
    }

    /** The block itself is asked first, as 1.7.10 did: a mod's logs hold up the roof of its forest, and the trees under it have room all the same. */
    protected boolean isReplaceable(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block == null || block.isAir(world, x, y, z) || block.isLeaves(world, x, y, z) || block.isWood(world, x, y, z) || func_150523_a(block);
    }
}
