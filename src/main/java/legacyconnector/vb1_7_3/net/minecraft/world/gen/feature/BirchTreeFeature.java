package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta's birch (MCP {@code WorldGenForest}): the small oak's shape one block taller, with birch leaves and logs (metadata 2). */
public class BirchTreeFeature extends Feature {
    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        int height = random.nextInt(3) + 5;
        if (y < 1 || y + height + 1 > 128) return false;
        for (int yy = y; yy <= y + height + 1; yy++) {
            int radius = yy == y ? 0 : yy >= y + height - 1 ? 2 : 1;
            for (int xx = x - radius; xx <= x + radius; xx++) for (int zz = z - radius; zz <= z + radius; zz++) {
                int id = yy < 128 ? world.getBlockId(xx, yy, zz) : -1;
                if (id != 0 && id != 18) return false;
            }
        }
        int soil = world.getBlockId(x, y - 1, z);
        if (soil != 2 && soil != 3 || y >= 128 - height - 1) return false;
        world.setBlockWithoutNotifyingNeighbors(x, y - 1, z, 3);
        for (int yy = y + height - 3; yy <= y + height; yy++) {
            int offset = yy - (y + height), radius = 1 - offset / 2;
            for (int xx = x - radius; xx <= x + radius; xx++) for (int zz = z - radius; zz <= z + radius; zz++) {
                // a corner is left out by chance, and always in the top layer (the random is asked there too)
                if (Math.abs(xx - x) == radius && Math.abs(zz - z) == radius && (random.nextInt(2) == 0 || offset == 0)) continue;
                if (mcc$leavesFit(world, xx, yy, zz)) world.setBlockWithoutNotifyingNeighbors(xx, yy, zz, 18, 2);
            }
        }
        for (int yy = y; yy < y + height; yy++) {
            int id = world.getBlockId(x, yy, z);
            if (id == 0 || id == 18) world.setBlockWithoutNotifyingNeighbors(x, yy, z, 17, 2);
        }
        return true;
    }

    /** Leaves go where nothing opaque is. Beta's opacity table counts leaves as opaque (they were built before the graphics setting reached them), so those of another tree stay. */
    static boolean mcc$leavesFit(World world, int x, int y, int z) {
        int id = world.getBlockId(x, y, z);
        return id != 18 && !Block.BLOCKS_OPAQUE[id];
    }
}
