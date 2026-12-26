package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's pine: the modern game's own feature (its successor) is placed. */
public class WorldGenTaiga1 extends WorldGenAbstractTree {
    public WorldGenTaiga1() {
        super(false);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position) {
        return mcc$modernTree(worldIn, net.minecraft.data.worldgen.features.TreeFeatures.PINE, rand, position);
    }

    @Override
    protected void mcc$drawHeight(Random rand) {
        int height = rand.nextInt(5) + 7;
        int bare = height - rand.nextInt(2) - 3;
        rand.nextInt(height - bare + 1);
    }
}
