package org.kylebeep.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A mod's carver written for 1.14.4 (no biomes handed over) or 1.15.2 (the opened surface as an {@code AtomicBoolean}) overrides the steps in that shape.
 * Without the older shapes on the stand-ins nothing is unresolved: the mod's methods are never called and the game's cave is carved instead.
 */
class OlderCarverShapesTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final List<String> CALLS = new ArrayList<>();

    static class Cave1144 extends CaveWorldCarver1165 {
        Cave1144() {
            super(null, 256);
        }

        @Override
        public boolean carve(ChunkAccess chunk, Random random, int seaLevel, int chunkX, int chunkZ, int originChunkX, int originChunkZ, BitSet mask,
                CarverConfiguration config) {
            CALLS.add("carve");
            return super.carve(chunk, random, seaLevel, chunkX, chunkZ, originChunkX, originChunkZ, mask, config);
        }

        @Override
        protected void genTunnel(ChunkAccess chunk, long seed, int seaLevel, int chunkX, int chunkZ, double x, double y, double z, float thickness, float yaw,
                float pitch, int start, int end, double yScale, BitSet mask) {
            CALLS.add("tunnel");
            super.genTunnel(chunk, seed, seaLevel, chunkX, chunkZ, x, y, z, thickness, yaw, pitch, start, end, yScale, mask);
        }

        @Override
        protected void genRoom(ChunkAccess chunk, long seed, int seaLevel, int chunkX, int chunkZ, double x, double y, double z, float radius, double yScale,
                BitSet mask) {
            CALLS.add("room");
        }

        @Override
        protected boolean carveSphere(ChunkAccess chunk, long seed, int seaLevel, int chunkX, int chunkZ, double x, double y, double z, double horizontal,
                double vertical, BitSet mask) {
            CALLS.add("sphere");
            return true;
        }
    }

    @Test
    void theStepsOfA1144CarverAreAsked() {
        CALLS.clear();
        Cave1144 cave = new Cave1144();
        for (int seed = 0; seed < 40; seed++) cave.carveStep(null, null, new Random(seed), 63, 0, 0, 0, 0, new BitSet(), null);
        assertEquals(40, CALLS.stream().filter("carve"::equals).count());
        assertTrue(CALLS.containsAll(List.of("tunnel", "room", "sphere")), CALLS.toString());
    }

    static class Blocks1144 extends UnderwaterCaveWorldCarver1165 {
        Blocks1144() {
            super(null);
        }

        @Override
        protected boolean carveBlock(ChunkAccess chunk, BitSet mask, Random random, BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos above,
                BlockPos.MutableBlockPos below, int seaLevel, int chunkX, int chunkZ, int x, int z, int localX, int y, int localZ, AtomicBoolean surface) {
            surface.set(true);
            return true;
        }
    }

    static class Blocks1152 extends CanyonWorldCarver1165 {
        Blocks1152() {
            super(null);
        }

        @Override
        protected boolean carveBlock(ChunkAccess chunk, Function<BlockPos, Biome> biomes, BitSet mask, Random random, BlockPos.MutableBlockPos pos,
                BlockPos.MutableBlockPos above, BlockPos.MutableBlockPos below, int seaLevel, int chunkX, int chunkZ, int x, int z, int localX, int y, int localZ,
                AtomicBoolean surface) {
            surface.set(true);
            return true;
        }
    }

    @Test
    void aBlockIsCarvedInEitherOlderShape() {
        for (WorldCarver1165 carver : List.of(new Blocks1144(), new Blocks1152())) {
            MutableBoolean surface = new MutableBoolean(false);
            assertTrue(carver.block(null, null, new BitSet(), new Random(0), null, null, null, 63, 0, 0, 0, 0, 0, 40, 0, surface));
            assertTrue(surface.isTrue(), carver.getClass().getSimpleName());
        }
        assertEquals(0, new CanyonWorldCarver1165(null).older);
    }
}
