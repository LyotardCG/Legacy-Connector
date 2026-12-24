package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.world.World;

/** Beta 1.7.3 {@code WorldGenLightStone1}: a glowstone (89) cluster hanging from netherrack (87), grown from the air block below it. */
public class GlowstoneClusterFeature extends Feature {
    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        if (!world.isAir(x, y, z)) return false;
        if (world.getBlockId(x, y + 1, z) != 87) return false;
        world.setBlock(x, y, z, 89);
        for (int i = 0; i < 1500; i++) {
            int bx = x + random.nextInt(8) - random.nextInt(8);
            int by = y - random.nextInt(12);
            int bz = z + random.nextInt(8) - random.nextInt(8);
            if (world.getBlockId(bx, by, bz) != 0) continue;
            int around = 0;
            for (int[] d : SIDES) if (world.getBlockId(bx + d[0], by + d[1], bz + d[2]) == 89) around++;
            if (around == 1) world.setBlock(bx, by, bz, 89);
        }
        return true;
    }

    private static final int[][] SIDES = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
}
