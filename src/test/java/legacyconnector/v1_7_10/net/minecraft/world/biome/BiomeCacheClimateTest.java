package legacyconnector.v1_7_10.net.minecraft.world.biome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A biome cache block carries the chunk manager's rainfall and temperatures, as vanilla's block constructor asked for them. */
class BiomeCacheClimateTest {
    /** A mod's chunk manager: its own rainfall (returned in a new array) and temperatures (written into the given one). */
    private static final class Climate extends WorldChunkManager {
        int rainfallCalls;
        int lastRainX;
        int lastRainZ;

        @Override
        public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int w, int h, boolean cache) {
            BiomeGenBase[] biomes = new BiomeGenBase[w * h];
            Arrays.fill(biomes, BiomeGenBase.plains);
            return biomes;
        }

        @Override
        public float[] getRainfall(float[] out, int x, int z, int w, int h) {
            rainfallCalls++;
            lastRainX = x;
            lastRainZ = z;
            float[] rain = new float[w * h];
            Arrays.fill(rain, 0.25F);
            return rain;
        }

        @Override
        public float[] getTemperatures(float[] out, int x, int z, int w, int h) {
            Arrays.fill(out, 0.75F);
            return out;
        }
    }

    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theCachedBlockOfAnAreaCarriesTheManagersClimateOnce() {
        Climate manager = new Climate();
        BiomeCache cache = new BiomeCache(manager);
        BiomeCacheBlock block = cache.getBiomeCacheBlock(37, -5);
        assertSame(block, cache.getBiomeCacheBlock(40, -1), "one area, one cached block");
        assertEquals(1, manager.rainfallCalls);
        assertEquals(32, manager.lastRainX);
        assertEquals(-16, manager.lastRainZ);
        for (int i = 0; i < 256; i++) {
            assertEquals(0.25F, block.rainfallValues[i]);
            assertEquals(0.75F, block.temperatureValues[i]);
        }
        assertSame(BiomeGenBase.plains, block.getBiomeGenAt(37, -5));
    }

    @Test
    void aBlockAModBuildsAsksTheCachesManager() {
        Climate manager = new Climate();
        BiomeCacheBlock block = new BiomeCacheBlock(new BiomeCache(manager), 2, 3);
        assertEquals(1, manager.rainfallCalls);
        assertEquals(32, manager.lastRainX);
        assertEquals(48, manager.lastRainZ);
        assertEquals(0.25F, block.rainfallValues[255]);
    }

    @Test
    void plainBiomeReadsDoNotAskForClimate() {
        Climate manager = new Climate();
        BiomeCache cache = new BiomeCache(manager);
        cache.getCachedBiomes(100, 100);
        cache.getBiomeGenAt(-300, 7);
        assertEquals(0, manager.rainfallCalls);
    }
}
