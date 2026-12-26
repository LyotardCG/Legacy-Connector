package legacyconnector.v1_7_10.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Big oak: the modern fancy oak feature. */
public class WorldGenBigTree extends WorldGenAbstractTree {
    public WorldGenBigTree(boolean notify) {
        super(notify);
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        // as 1.7.10: one number of the mod's random, also when the tree finds no place; the shape comes from a random of the tree's own
        Random own = new Random(random.nextLong());
        return ModernFeature.tree(world, "fancy_oak", own, x, y, z);
    }
}
