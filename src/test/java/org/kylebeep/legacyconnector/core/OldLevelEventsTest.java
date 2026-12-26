package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.LevelEvents1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LevelEvents1710;

/** The world effects of 1.7.10 and 1.12.2 against the switches of their RenderGlobal and 1.21.1's LevelRenderer. */
class OldLevelEventsTest {
    private static final int OLD = OldLevelEvents.V1710, OLDER12 = OldLevelEvents.V1122;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    @Test
    void theEffectsOf1710() {
        assertArrayEquals(new int[] {OLD | 2005, 0}, LevelEvents1710.toModern(2005, 0)); // no sound: 1.21.1's bone meal event has one
        assertArrayEquals(new int[] {OLD | 2005, -3}, LevelEvents1710.toModern(2005, -3));
        assertArrayEquals(new int[] {OLD | 2006, 7}, LevelEvents1710.toModern(2006, 7)); // 1.21.1: the dragon's breath
        assertArrayEquals(new int[] {OLD | 2000, 4}, LevelEvents1710.toModern(2000, 4));
        assertArrayEquals(new int[] {OLD | 1003, 0}, LevelEvents1710.toModern(1003, 0));
        assertArrayEquals(new int[] {1009, 0}, LevelEvents1710.toModern(1004, 1));
        assertArrayEquals(new int[] {1011, 0}, LevelEvents1710.toModern(1005, 0)); // no disc stops the record
        assertArrayEquals(new int[] {1011, 0}, LevelEvents1710.toModern(1005, 280));
        assertNull(LevelEvents1710.toModern(1018, 0)); // known as a broadcast only
        assertNull(LevelEvents1710.toModern(1006, 0));
    }

    @Test
    void splashesOf1710() {
        assertEquals(2007, LevelEvents1710.toModern(2002, 16453)[0]); // healing
        int[] fire = LevelEvents1710.toModern(2002, 16451);
        assertEquals(2002, fire[0]);
        assertEquals(legacyconnector.v1_7_10.net.minecraft.potion.PotionHelper.func_77915_a(16451, false), fire[1]);
        assertArrayEquals(new int[] {2002, 0x385DC6}, LevelEvents1710.toModern(2002, 0)); // a bottle of experience
    }

    @Test
    void theTwoBroadcastsOf1710() {
        assertEquals(1023, LevelEvents1710.broadcast(1013));
        assertEquals(1028, LevelEvents1710.broadcast(1018));
        assertEquals(-1, LevelEvents1710.broadcast(1003));
    }

    @Test
    void theEffectsOf1122() {
        for (int same : new int[] {1000, 1004, 1015, 1022, 1027, 1029, 1035, 2002, 2007, 3000, 3001}) {
            assertArrayEquals(new int[] {same, 5}, LevelEvents1122.toModern(null, same, 5));
        }
        for (int gone : new int[] {1003, 1005, 1006, 1007, 1008, 1011, 1012, 1013, 1014, 1036, 1037, 2000, 2005}) {
            assertArrayEquals(new int[] {OLDER12 | gone, 5}, LevelEvents1122.toModern(null, gone, 5));
        }
        assertArrayEquals(new int[] {1009, 0}, LevelEvents1122.toModern(null, 1009, 1));
        assertArrayEquals(new int[] {1011, 0}, LevelEvents1122.toModern(null, 1010, 0));
        assertArrayEquals(new int[] {2006, 1}, LevelEvents1122.toModern(null, 2006, 0));
        assertNull(LevelEvents1122.toModern(null, 1048, 0)); // 1.21.1: a skeleton that turned into a stray
        assertNull(LevelEvents1122.toModern(null, 1505, 0));
    }

    /** {x, y, z, vx, vy, vz} of every particle. */
    private static List<double[]> smoke(int data) {
        List<double[]> seen = new ArrayList<>();
        var level = (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (p, m, a) -> {
            if (!m.getName().equals("addParticle")) throw new UnsupportedOperationException(m.toString());
            seen.add(new double[] {(double) a[1], (double) a[2], (double) a[3], (double) a[4], (double) a[5], (double) a[6]});
            return null;
        });
        OldLevelEvents.smoke(level, RandomSource.create(3), new BlockPos(10, 60, 20), data);
        return seen;
    }

    @Test
    void smokeGoesWhereTheOffsetPoints() {
        for (double[] s : smoke(5)) { // east: dx 1, dz 0
            assertEquals(11.11, s[0], 1e-9);
            assertEquals(60.5, s[1], 0.25);
            assertEquals(20.5, s[2], 0.25);
            assertTrue(s[3] > -0.05 && s[3] < 0.27);
            assertEquals(-0.03, s[4], 0.06); // it sinks
        }
        double[] corner = smoke(0).get(0); // north-west, which no direction of 1.21.1 says
        assertEquals(9.89, corner[0], 0.26);
        assertEquals(19.89, corner[2], 0.26);
        for (double[] s : smoke(4)) { // a dispenser that looks up or down
            assertEquals(10.5, s[0], 1e-9);
            assertEquals(20.5, s[2], 1e-9);
        }
        assertEquals(10, smoke(7).size());
    }

    private static final class World1710 extends legacyconnector.v1_7_10.net.minecraft.world.World {
        final List<String> names = new ArrayList<>();
        final List<Double> heights = new ArrayList<>();
        legacyconnector.v1_7_10.net.minecraft.block.Block block;

        World1710(legacyconnector.v1_7_10.net.minecraft.block.Block block) {
            super((LevelAccessor) null);
            this.block = block;
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.block.Block getBlock(int x, int y, int z) {
            return block;
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return 0;
        }

        @Override
        public void spawnParticle(String name, double x, double y, double z, double vx, double vy, double vz) {
            names.add(name);
            heights.add(y);
        }
    }

    private static World1710 growth1710(legacyconnector.v1_7_10.net.minecraft.block.Block block, int count) {
        var world = new World1710(block);
        legacyconnector.v1_7_10.net.minecraft.item.ItemDye.func_150918_a(world, 0, 64, 0, count);
        return world;
    }

    @Test
    void growthOf1710CountsAsTheOldGameDid() {
        var stone = legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone;
        assertEquals(15, growth1710(stone, 0).names.size()); // no first one in the middle, not three times as many over a solid block
        assertEquals(0, growth1710(stone, -1).names.size());
        assertEquals("happyVillager", growth1710(stone, 1).names.get(0));
        var air = growth1710(legacyconnector.v1_7_10.net.minecraft.init.Blocks.air, 400); // over the whole block
        assertEquals(400, air.names.size());
        assertTrue(air.heights.stream().anyMatch(y -> y > 64.9) && air.heights.stream().allMatch(y -> y < 65.0));
        var slab = growth1710(new legacyconnector.v1_7_10.net.minecraft.block.Block(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock) {
            @Override
            public void setBlockBoundsBasedOnState(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
                setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
            }
        }, 400);
        assertTrue(slab.heights.stream().anyMatch(y -> y > 64.4) && slab.heights.stream().allMatch(y -> y <= 64.5));
    }

    private static final class World1122 extends legacyconnector.v1_12_2.net.minecraft.world.World {
        final List<EnumParticleTypes> seen = new ArrayList<>();
        final List<Double> heights = new ArrayList<>();
        final IBlockState state;

        World1122(IBlockState state) {
            super((LevelAccessor) null);
            this.state = state;
        }

        @Override
        public IBlockState getBlockState(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
            return state;
        }

        @Override
        public void spawnParticle(EnumParticleTypes type, double x, double y, double z, double vx, double vy, double vz, int... more) {
            seen.add(type);
            heights.add(y);
        }
    }

    private static World1122 growth1122(legacyconnector.v1_12_2.net.minecraft.block.Block block, int count) {
        var world = new World1122(block.getDefaultState());
        legacyconnector.v1_12_2.net.minecraft.item.ItemDye.spawnBonemealParticles(world, new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(0, 64, 0), count);
        return world;
    }

    @Test
    void growthOf1122CountsAsTheOldGameDid() {
        var stone = legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE;
        assertEquals(15, growth1122(stone, 0).seen.size());
        assertEquals(0, growth1122(stone, -1).seen.size());
        assertEquals(EnumParticleTypes.VILLAGER_HAPPY, growth1122(stone, 1).seen.get(0));
        var air = growth1122(legacyconnector.v1_12_2.net.minecraft.init.Blocks.AIR, 400);
        assertEquals(400, air.seen.size());
        assertTrue(air.heights.stream().anyMatch(y -> y > 64.9) && air.heights.stream().allMatch(y -> y < 65.0));
    }
}
