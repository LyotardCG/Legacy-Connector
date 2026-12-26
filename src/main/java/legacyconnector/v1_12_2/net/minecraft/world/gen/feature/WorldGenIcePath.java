package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;

/** 1.12.2's packed ice patch: a disc on snow blocks only, of the width given. The modern feature leaves the test for snow to its placement. */
public class WorldGenIcePath extends WorldGenerator {
    private final int basePathWidth;

    public WorldGenIcePath(int basePathWidthIn) {
        super(false);
        this.basePathWidth = basePathWidthIn;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position) {
        while (worldIn.isAirBlock(position) && position.getY() > 2) position = position.down();
        if (!modern(worldIn, position).is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK)) return false;
        int r = rand.nextInt(basePathWidth - 2) + 2;
        for (int x = position.getX() - r; x <= position.getX() + r; ++x) {
            for (int z = position.getZ() - r; z <= position.getZ() + r; ++z) {
                int dx = x - position.getX(), dz = z - position.getZ();
                if (dx * dx + dz * dz > r * r) continue;
                for (int y = position.getY() - 1; y <= position.getY() + 1; ++y) {
                    BlockPos p = new BlockPos(x, y, z);
                    var s = modern(worldIn, p);
                    if (WorldGenClay.dirt(s) || s.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK) || s.is(net.minecraft.world.level.block.Blocks.ICE)) {
                        worldIn.setBlockState(p, Blocks.PACKED_ICE.getDefaultState(), 2);
                    }
                }
            }
        }
        return true;
    }

    private static net.minecraft.world.level.block.state.BlockState modern(World world, BlockPos pos) {
        return StatesBridge1122.toModern(world.getBlockState(pos));
    }
}
