package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.IChunkProvider;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkGenerator;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkProvider189;
import legacyconnector.v1_12_2.net.minecraftforge.common.DimensionManager;
import org.junit.jupiter.api.Test;

/** 1.8 world generation on the 1.12.2 shim: a mod's IChunkProvider as the generator, and dimensions registered with provider ids. */
class Worldgen189Test {
    /** What a 1.8 mod's generator looks like after the loader: the 1.8 methods only. */
    private static class Generator implements IChunkProvider189 {
        final List<String> calls = new ArrayList<>();

        @Override
        public Chunk provideChunk(int x, int z) {
            calls.add("provide " + x + " " + z);
            return null;
        }

        @Override
        public void populate(IChunkProvider provider, int x, int z) {
            calls.add("populate " + (provider == this) + " " + x + " " + z);
        }

        @Override
        public boolean populateChunk(IChunkProvider provider, Chunk chunk, int x, int z) {
            calls.add("structures " + x + " " + z);
            return true;
        }
    }

    /** A 1.8 provider: no DimensionType. */
    public static class MarsWorldProvider extends WorldProvider {
    }

    @Test
    void theNewMembersReachTheOldOnes() {
        Generator g = new Generator();
        IChunkGenerator hosted = g;
        hosted.generateChunk(3, -4);
        hosted.populate(3, -4);
        assertTrue(hosted.generateStructures(null, 1, 2));
        assertEquals(List.of("provide 3 -4", "populate true 3 -4", "structures 1 2"), g.calls);
    }

    @Test
    void callsDispatchOnWhatTheObjectIs() {
        Generator g = new Generator();
        Worldgen189.provideChunk(g, 1, 1);
        Worldgen189.populate(g, null, 1, 1);
        assertEquals(List.of("provide 1 1", "populate false 1 1"), g.calls);
        assertSame(g, Worldgen189.generator(g));
        assertNull(Worldgen189.generator(null));
        assertTrue(Worldgen189.chunkExists(g, 0, 0));
    }

    @Test
    void providerIds() {
        int id = 7189;
        assertTrue(Worldgen189.registerProviderType(id, MarsWorldProvider.class, false));
        assertFalse(Worldgen189.registerProviderType(id, MarsWorldProvider.class, false), "taken");
        assertThrows(IllegalArgumentException.class, () -> Worldgen189.registerDimension(id + 1, id + 1));
        Worldgen189.registerDimension(id + 1, id);
        assertEquals(id, Worldgen189.getProviderType(id + 1));
        assertEquals(0, Worldgen189.getProviderType(0));
        assertEquals(-1, Worldgen189.getProviderType(-1));
        assertEquals("Mars", DimensionManager.getProviderType(id + 1).getName());
        WorldProvider made = DimensionManager.createProviderFor(id + 1);
        assertInstanceOf(MarsWorldProvider.class, made);
        assertEquals("Mars", made.getDimensionType().getName(), "a 1.8 provider has no type of its own");
        assertArrayEquals(new int[] {id + 1}, Worldgen189.unregisterProviderType(id));
        assertFalse(DimensionManager.isDimensionRegistered(id + 1));
        assertArrayEquals(new int[0], Worldgen189.unregisterProviderType(id));
    }

    @Test
    void noSkyIsTheOldFieldsMeaning() {
        WorldProvider p = new MarsWorldProvider();
        assertTrue(p.hasSkyLight());
        p.mcc$setNoSky(true);
        assertFalse(p.hasSkyLight());
        assertTrue(p.hasNoSky());
        p.mcc$setNoSky(false);
        assertTrue(p.hasSkyLight());
    }

    @Test
    void aStructuresPiecesAreTheListItKeeps() {
        var start = new legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureStart(0, 0);
        assertSame(start.getComponents(), Worldgen189.components(start));
    }
}
