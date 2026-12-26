package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;

/**
 * 1.12.2's clay patch: a disc under water, of the size the decorator gives. The modern feature has no test for water of its own (its placement asks), so
 * mod dimensions had clay in dry ground.
 */
public class WorldGenClay extends WorldGenerator {
    private final int numberOfBlocks;

    public WorldGenClay(int numBlocks) {
        super(false);
        this.numberOfBlocks = numBlocks;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position) {
        if (worldIn.getBlockState(position).getMaterial() != Material.WATER) return false;
        int r = rand.nextInt(numberOfBlocks - 2) + 2;
        for (int x = position.getX() - r; x <= position.getX() + r; ++x) {
            for (int z = position.getZ() - r; z <= position.getZ() + r; ++z) {
                int dx = x - position.getX(), dz = z - position.getZ();
                if (dx * dx + dz * dz > r * r) continue;
                for (int y = position.getY() - 1; y <= position.getY() + 1; ++y) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (dirtOrClay(StatesBridge1122.toModern(worldIn.getBlockState(p)))) worldIn.setBlockState(p, Blocks.CLAY.getDefaultState(), 2);
                }
            }
        }
        return true;
    }

    /** 1.12.2's dirt block: coarse dirt and podzol were kinds of it. */
    static boolean dirt(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(net.minecraft.world.level.block.Blocks.DIRT) || state.is(net.minecraft.world.level.block.Blocks.COARSE_DIRT)
                || state.is(net.minecraft.world.level.block.Blocks.PODZOL);
    }

    private static boolean dirtOrClay(net.minecraft.world.level.block.state.BlockState state) {
        return dirt(state) || state.is(net.minecraft.world.level.block.Blocks.CLAY);
    }
}
