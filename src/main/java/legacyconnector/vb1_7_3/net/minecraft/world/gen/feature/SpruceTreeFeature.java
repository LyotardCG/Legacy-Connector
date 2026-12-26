package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta's wide spruce (MCP {@code WorldGenTaiga2}): rings of leaves that grow and shrink towards the ground, metadata 1. */
public class SpruceTreeFeature extends Feature {
    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        int height = random.nextInt(4) + 6;
        int bareTrunk = 1 + random.nextInt(2);
        int widest = 2 + random.nextInt(2);
        if (y < 1 || y + height + 1 > 128) return false;
        for (int yy = y; yy <= y + height + 1; yy++) {
            int radius = yy - y < bareTrunk ? 0 : widest;
            for (int xx = x - radius; xx <= x + radius; xx++) for (int zz = z - radius; zz <= z + radius; zz++) {
                int id = yy < 128 ? world.getBlockId(xx, yy, zz) : -1;
                if (id != 0 && id != 18) return false;
            }
        }
        int soil = world.getBlockId(x, y - 1, z);
        if (soil != 2 && soil != 3 || y >= 128 - height - 1) return false;
        world.setBlockWithoutNotifyingNeighbors(x, y - 1, z, 3);
        // from the top down: a ring widens by one until it reaches the limit, then starts again narrow under a higher limit
        int radius = random.nextInt(2), limit = 1, restart = 0;
        for (int yy = y + height; yy >= y + bareTrunk; yy--) {
            for (int xx = x - radius; xx <= x + radius; xx++) for (int zz = z - radius; zz <= z + radius; zz++) {
                boolean corner = radius > 0 && Math.abs(xx - x) == radius && Math.abs(zz - z) == radius;
                if (!corner && BirchTreeFeature.mcc$leavesFit(world, xx, yy, zz)) world.setBlockWithoutNotifyingNeighbors(xx, yy, zz, 18, 1);
            }
            if (radius < limit) {
                radius++;
            } else {
                radius = restart;
                restart = 1;
                limit = Math.min(limit + 1, widest);
            }
        }
        int top = y + height - random.nextInt(3);
        for (int yy = y; yy < top; yy++) {
            int id = world.getBlockId(x, yy, z);
            if (id == 0 || id == 18) world.setBlockWithoutNotifyingNeighbors(x, yy, z, 17, 1);
        }
        return true;
    }
}
