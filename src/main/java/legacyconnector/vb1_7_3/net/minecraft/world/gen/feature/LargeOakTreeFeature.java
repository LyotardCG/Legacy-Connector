package legacyconnector.vb1_7_3.net.minecraft.world.gen.feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.util.math.MathHelper;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta's branched oak (MCP {@code WorldGenBigTree}): a trunk with straight branches, each ending in a ball of leaves. It draws from a random of
 * its own, seeded by one long of the caller's. The height is chosen once per object and kept for its later trees, as in Beta.
 */
public class LargeOakTreeFeature extends Feature {
    private static final int LEAVES = 18, LOG = 17;
    private static final double TRUNK_SCALE = 0.618, BRANCH_SLOPE = 0.381;

    /** A ball of leaves whose lowest layer is at y; its branch leaves the trunk at trunkY. */
    private record Branch(int x, int y, int z, int trunkY) {}

    private final Random random = new Random();
    private World world;
    private int originX, originY, originZ;
    private int height;
    private int maxTrunkHeight = 12;
    private int clusterHeight = 4;
    private double branchLengthScale = 1.0;
    private double foliageDensity = 1.0;

    /** MCP {@code func_517_a}: height scale, branch length, leaf density. */
    @Override
    public void prepare(double heightScale, double branchLength, double density) {
        maxTrunkHeight = (int) (heightScale * 12.0);
        if (heightScale > 0.5) clusterHeight = 5;
        branchLengthScale = branchLength;
        foliageDensity = density;
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        this.world = world;
        this.random.setSeed(random.nextLong());
        originX = x;
        originY = y;
        originZ = z;
        try {
            if (height == 0) height = 5 + this.random.nextInt(maxTrunkHeight);
            if (!fits()) return false;
            int trunkHeight = Math.min((int) (height * TRUNK_SCALE), height - 1);
            List<Branch> branches = branches(originY + trunkHeight);
            for (Branch branch : branches)
                for (int layer = 0; layer < clusterHeight; layer++)
                    disc(branch.x, branch.y + layer, branch.z, layer == 0 || layer == clusterHeight - 1 ? 2.0F : 3.0F);
            line(x, y, z, x, y + trunkHeight, z, true);
            // no branch in the lowest fifth of the tree
            for (Branch branch : branches)
                if (branch.trunkY - y >= height * 0.2) line(x, branch.trunkY, z, branch.x, branch.y, branch.z, true);
            return true;
        } finally {
            this.world = null; // Beta kept its one world here; a view of a modern level must not outlive it in a mod's static generator
        }
    }

    /** Grass or dirt below and room for the trunk; a trunk that is stopped after six blocks or more makes a lower tree. */
    private boolean fits() {
        int soil = world.getBlockId(originX, originY - 1, originZ);
        if (soil != 2 && soil != 3) return false;
        int free = line(originX, originY, originZ, originX, originY + height - 1, originZ, false);
        if (free == -1) return true;
        if (free < 6) return false;
        height = free;
        return true;
    }

    /** The leaf balls from the top down: the one over the trunk, then per layer as many as the density asks for where a branch can reach. */
    private List<Branch> branches(int trunkTop) {
        int perLayer = Math.max(1, (int) (1.382 + Math.pow(foliageDensity * height / 13.0, 2.0)));
        int layerY = originY + height - clusterHeight;
        var result = new ArrayList<Branch>();
        result.add(new Branch(originX, layerY, originZ, trunkTop));
        layerY--;
        for (int layer = height - clusterHeight; layer >= 0; layer--, layerY--) {
            float reach = reach(layer);
            if (reach < 0.0F) continue;
            for (int i = 0; i < perLayer; i++) {
                double length = branchLengthScale * (reach * (random.nextFloat() + 0.328));
                double angle = random.nextFloat() * 2.0 * 3.14159;
                int x = MathHelper.floor(length * Math.sin(angle) + originX + 0.5);
                int z = MathHelper.floor(length * Math.cos(angle) + originZ + 0.5);
                if (line(x, layerY, z, x, layerY + clusterHeight, z, false) != -1) continue;
                double dx = originX - x, dz = originZ - z;
                double joint = layerY - Math.sqrt(dx * dx + dz * dz) * BRANCH_SLOPE;
                int trunkY = joint > trunkTop ? trunkTop : (int) joint;
                if (line(originX, trunkY, originZ, x, layerY, z, false) == -1) result.add(new Branch(x, layerY, z, trunkY));
            }
        }
        return result;
    }

    /** How far branches reach out at a layer: a ball around the middle of the tree, nothing in its lowest three tenths. */
    private float reach(int layer) {
        if (layer < height * 0.3) return -1.618F;
        float half = height / 2.0F, off = height / 2.0F - layer;
        if (off == 0.0F) return half * 0.5F;
        if (Math.abs(off) >= half) return 0.0F;
        return (float) Math.sqrt(Math.pow(Math.abs(half), 2.0) - Math.pow(Math.abs(off), 2.0)) * 0.5F;
    }

    private void disc(int x, int y, int z, float radius) {
        int r = (int) (radius + 0.618);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.sqrt(Math.pow(Math.abs(dx) + 0.5, 2.0) + Math.pow(Math.abs(dz) + 0.5, 2.0)) > radius) continue;
            int id = world.getBlockId(x + dx, y, z + dz);
            if (id == 0 || id == LEAVES) world.setBlockWithoutNotifyingNeighbors(x + dx, y, z + dz, LEAVES);
        }
    }

    /**
     * Walks from one block to the other along the longest axis. With {@code place} it puts logs there; otherwise it answers -1 when the way is
     * free (air and leaves), else the number of steps to what is in it. Beta rounded the two differently (placing goes through block centres).
     */
    private int line(int x1, int y1, int z1, int x2, int y2, int z2, boolean place) {
        int dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        int main = dx;
        if (Math.abs(dy) > Math.abs(main)) main = dy;
        if (Math.abs(dz) > Math.abs(main)) main = dz;
        if (main == 0) return -1;
        int step = Integer.signum(main);
        double sx = (double) dx / main, sy = (double) dy / main, sz = (double) dz / main, shift = place ? 0.5 : 0.0;
        for (int i = 0; i != main + step; i += step) {
            int x = MathHelper.floor(x1 + i * sx + shift), y = MathHelper.floor(y1 + i * sy + shift), z = MathHelper.floor(z1 + i * sz + shift);
            if (place) {
                world.setBlockWithoutNotifyingNeighbors(x, y, z, LOG);
                continue;
            }
            int id = world.getBlockId(x, y, z);
            if (id != 0 && id != LEAVES) return Math.abs(i);
        }
        return -1;
    }
}
