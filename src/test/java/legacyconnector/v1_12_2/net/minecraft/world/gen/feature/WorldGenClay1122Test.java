package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's clay: under water only, and no random number taken on dry land. The numbers follow from the original's bytecode. */
class WorldGenClay1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Dirt up to y 10, above it what the test says. */
    private static class Ground extends World {
        final IBlockState above;
        final Map<BlockPos, IBlockState> set = new HashMap<>();

        Ground(IBlockState above) {
            super((LevelAccessor) null);
            this.above = above;
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            IBlockState s = set.get(pos);
            return s != null ? s : pos.getY() <= 10 ? Blocks.DIRT.getDefaultState() : above;
        }

        @Override
        public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            set.put(pos, state);
            return true;
        }
    }

    @Test
    void dryGroundStaysAndTheRandomIsNotTouched() {
        Ground w = new Ground(Blocks.AIR.getDefaultState());
        Random rand = new Random(3L);
        assertFalse(new WorldGenClay(4).generate(w, rand, new BlockPos(0, 11, 0)));
        assertTrue(w.set.isEmpty());
        assertEquals(new Random(3L).nextInt(), rand.nextInt());
    }

    @Test
    void underWaterADiscOfTheDecoratorsSizeBecomesClay() {
        for (long seed = 0; seed < 8; seed++) {
            Ground w = new Ground(Blocks.WATER.getDefaultState());
            Random rand = new Random(seed), original = new Random(seed);
            assertTrue(new WorldGenClay(4).generate(w, rand, new BlockPos(0, 11, 0)));
            int r = original.nextInt(4 - 2) + 2;
            assertEquals(original.nextInt(), rand.nextInt());
            assertEquals(r == 2 ? 13 : 29, w.set.size(), "radius " + r); // the one layer of dirt within reach: x*x + z*z <= r*r
            for (var e : w.set.entrySet()) {
                assertEquals(10, e.getKey().getY());
                assertEquals(Blocks.CLAY, e.getValue().getBlock());
            }
        }
    }
}
