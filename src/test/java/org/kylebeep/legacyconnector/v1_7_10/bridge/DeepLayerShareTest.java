package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.concurrent.locks.ReentrantLock;
import legacyconnector.v1_7_10.cpw.mods.fml.common.IWorldGenerator;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.IChunkProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.LegacyConfig.DeepMode;

/** The normal pass leaves blocks to a deep pass only when that pass runs and keeps ores. */
class DeepLayerShareTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static class Base implements IWorldGenerator {
        @Override
        public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator, IChunkProvider provider) {}
    }

    private static final class Ores extends Base {}
    private static final class Rock extends Base {}
    private static final class Dungeon extends Base {}
    private static final class Both extends Base {}
    private static final class Unknown extends Base {}

    private static DeepLayer1710.Generator register(IWorldGenerator g) {
        return DeepLayer1710.register(g, 0, new ReentrantLock());
    }

    private static boolean learn(IWorldGenerator g, Boolean kept, boolean structure) {
        return DeepLayer1710.learn(g.getClass().getName(), kept, structure);
    }

    @Test
    void anOreGeneratorIsSharedOnceItsDeepPassKeptAnOre() {
        var ores = new Ores();
        var g = register(ores);
        assertEquals(DeepMode.OFF, DeepLayer1710.shared(ores, -64), "nothing known yet: the normal pass places everything");
        assertFalse(learn(ores, true, false));
        assertEquals(DeepMode.SHIFTED, DeepLayer1710.shared(ores, -64));
        assertEquals(DeepMode.OFF, DeepLayer1710.shared(ores, 0), "a dimension that starts at 0 has no deep pass");
        assertTrue(DeepLayer1710.runs(g));
    }

    @Test
    void rockWithoutTheTagIsSharedToo() {
        var rock = new Rock();
        register(rock);
        learn(rock, false, false);
        assertEquals(DeepMode.SHIFTED, DeepLayer1710.shared(rock, -64));
    }

    @Test
    void aStructureGeneratorKeepsItsWalls() {
        var dungeon = new Dungeon();
        var g = register(dungeon);
        assertFalse(learn(dungeon, false, true), "walls kept beside a refused tile entity prove no ore");
        assertEquals(DeepMode.OFF, DeepLayer1710.shared(dungeon, -64));
        assertTrue(learn(dungeon, null, true), "its deep pass stops");
        assertFalse(DeepLayer1710.runs(g));
        assertEquals(DeepMode.OFF, DeepLayer1710.shared(dungeon, -64));
        learn(dungeon, true, false);
        assertEquals(DeepMode.OFF, DeepLayer1710.shared(dungeon, -64), "a stopped deep pass is never relied on");
    }

    @Test
    void aGeneratorWithOresAndStructuresKeepsItsDeepPass() {
        var both = new Both();
        var g = register(both);
        assertFalse(learn(both, true, true));
        assertFalse(learn(both, null, true));
        assertTrue(DeepLayer1710.runs(g));
        assertEquals(DeepMode.SHIFTED, DeepLayer1710.shared(both, -64));
    }

    private static final class Pylon extends Base {}
    private static final class OresBesideTowers extends Base {}

    @Test
    void aFewStoppedRunsSettleAStructureGenerator() {
        var pylon = new Pylon();
        var g = register(pylon);
        for (int i = 1; i < DeepLayer1710.STOPS; i++) {
            assertFalse(DeepLayer1710.learnStopped(g.className(), null));
            assertTrue(DeepLayer1710.runs(g), "it may still turn out to place ores");
        }
        assertTrue(DeepLayer1710.learnStopped(g.className(), null));
        assertFalse(DeepLayer1710.runs(g));
    }

    @Test
    void anOreSeenBetweenStoppedRunsKeepsTheDeepPass() {
        var both = new OresBesideTowers();
        var g = register(both);
        assertFalse(DeepLayer1710.learnStopped(g.className(), null));
        assertFalse(learn(both, true, false));
        for (int i = 0; i < 2 * DeepLayer1710.STOPS; i++) assertFalse(DeepLayer1710.learnStopped(g.className(), null));
        assertTrue(DeepLayer1710.runs(g));
    }

    @Test
    void anUnregisteredGeneratorHasNoDeepPass() {
        assertEquals(DeepMode.OFF, DeepLayer1710.shared(new Unknown(), -64));
    }
}
