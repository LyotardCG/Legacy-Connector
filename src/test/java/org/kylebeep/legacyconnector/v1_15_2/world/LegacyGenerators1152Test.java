package org.kylebeep.legacyconnector.v1_15_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.world.GeneratorBridge1165;

/** The 1.15 terrains a mod's dimension takes from the game: the filled blocks agree with the heights the generator answers, inside 1.15's 0 to 255. */
class LegacyGenerators1152Test {
    private static HolderLookup.Provider lookup;

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        lookup = net.minecraft.data.registries.VanillaRegistries.createLookup();
    }

    private static ProtoChunk filled(LegacyNoiseGenerator1152 generator, ChunkPos pos) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(0, 256), biomes(), null);
        generator.fillFromNoise(null, chunk);
        return chunk;
    }

    private static net.minecraft.core.Registry<Biome> biomes() {
        var registry = new net.minecraft.core.MappedRegistry<>(Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
        lookup.lookupOrThrow(Registries.BIOME).listElements().forEach(h -> registry.register(h.key(), h.value(), net.minecraft.core.RegistrationInfo.BUILT_IN));
        return registry.freeze();
    }

    private static FixedBiomeSource plains() {
        return new FixedBiomeSource(lookup.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
    }

    @Test
    void theOverworldTerrainHasGroundAndSea() {
        LegacyOverworldGenerator1152 generator = new LegacyOverworldGenerator1152(null, plains(), new LegacyOverworldSettings1152());
        ProtoChunk chunk = filled(generator, new ChunkPos(3, -5));
        assertEquals(Blocks.STONE, chunk.getBlockState(new net.minecraft.core.BlockPos(48, 1, -80)).getBlock());
        for (int[] at : new int[][] {{0, 0}, {5, 9}, {15, 15}}) {
            int x = 48 + at[0];
            int z = -80 + at[1];
            int height = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at[0], at[1]) + 1;
            assertEquals(height, generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG), "the height answered is the height filled");
            assertTrue(height >= 63 && height < 128, "plains are near the sea level: " + height);
        }
    }

    @Test
    void theDebugTypeHasItsSettingsAndNoGround() {
        LegacyDebugSettings1152 settings = LegacyGeneratorType1152.DEBUG.createSettings();
        assertEquals(256, settings.getBedrockFloorPosition());
        LegacyDebugGenerator1152 generator = LegacyGeneratorType1152.DEBUG.create(null, plains(), settings);
        assertEquals(settings, generator.getSettings());
        assertEquals(0, generator.getBaseHeight(5, 5, Heightmap.Types.WORLD_SURFACE_WG));
        assertEquals(false, LegacyGeneratorType1152.DEBUG.isPublic());
    }

    @Test
    void theNetherAndTheEndKeepTheirHeightAndSea() {
        LegacyNetherGenerator1152 nether = new LegacyNetherGenerator1152(null, plains(), new LegacyNetherSettings1152());
        assertEquals(128, nether.getGenDepth());
        assertEquals(32, nether.getSeaLevel());
        // the default the loader adds to a mod's subclass (forward/1.16.5/mc-defaults.tsv) answers the same
        assertEquals(128, GeneratorBridge1165.getGenDepth(nether));
        assertEquals(32, GeneratorBridge1165.getSeaLevel(nether));
        assertEquals(256, GeneratorBridge1165.getGenDepth(new Object()));
        ProtoChunk chunk = filled(nether, new ChunkPos(0, 0));
        for (int y = 128; y < 256; y += 16) assertTrue(chunk.getBlockState(new net.minecraft.core.BlockPos(4, y, 4)).isAir());
        assertEquals(0, new LegacyEndGenerator1152(null, plains(), new LegacyEndSettings1152()).getSeaLevel());
    }
}
