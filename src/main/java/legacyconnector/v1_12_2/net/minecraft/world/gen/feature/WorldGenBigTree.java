package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's big oak: the modern game's own feature (its successor) is placed. */
public class WorldGenBigTree extends WorldGenAbstractTree {
    public WorldGenBigTree(boolean notify) {
        super(notify);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position) {
        // as 1.12.2: one number of the mod's random, also when the tree finds no place; the shape comes from a random of the tree's own
        Random own = new Random(rand.nextLong());
        return mcc$modernTree(worldIn, net.minecraft.data.worldgen.features.TreeFeatures.FANCY_OAK, own, position);
    }
}
