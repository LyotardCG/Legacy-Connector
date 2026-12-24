package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Row 109a: 1.16's {@code status.generate(level, generator, templates, light, toFull, chunks)} (Just Enough Resources' profiler runs the full status
 * over a square of its own chunks): the full status hands the centre chunk to {@code toFull}, a mod's status runs its own 1.16 task, and a step that
 * cannot run completes the future exceptionally instead of throwing.
 */
class ChunkStatusGenerate1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A 3x3 square of chunks, rows of x for each z (1.16's order); the centre is index 4. */
    private static List<ChunkAccess> square() {
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
        net.minecraft.core.Registry.register(biomes, net.minecraft.world.level.biome.Biomes.PLAINS,
                net.minecraft.data.registries.VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME)
                        .getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value());
        List<ChunkAccess> chunks = new ArrayList<>();
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) chunks.add(new ProtoChunk(new ChunkPos(10 + x, 20 + z), UpgradeData.EMPTY, LevelHeightAccessor.create(0, 256), biomes, null));
        }
        return chunks;
    }

    @Test
    void theFullStatusHandsTheCentreToTheLoader() {
        List<ChunkAccess> chunks = square();
        AtomicReference<ChunkAccess> loaded = new AtomicReference<>();
        CompletableFuture<?> answer = CompletableFuture.completedFuture("done");
        CompletableFuture<?> out = ChunkStatuses1165.generate(ChunkStatus.FULL, null, null, null, null, c -> {
            loaded.set(c);
            return answer;
        }, chunks);
        assertSame(chunks.get(4), loaded.get());
        assertSame(answer, out);
    }

    @Test
    void aModStatusRunsItsTask() {
        List<ChunkAccess> chunks = square();
        AtomicReference<ChunkAccess> worked = new AtomicReference<>();
        ChunkStatus own = ChunkStatuses1165.create("legacyconnector_test_generate", ChunkStatus.EMPTY, 0, EnumSet.noneOf(Heightmap.Types.class),
                ChunkType.PROTOCHUNK, (status, level, generator, templates, light, toFull, neighbours, chunk) -> {
                    worked.set(chunk);
                    assertSame(chunks, neighbours);
                    return CompletableFuture.completedFuture(com.mojang.datafixers.util.Either.left(chunk));
                }, null);
        CompletableFuture<?> out = ChunkStatuses1165.generate(own, null, null, null, null, c -> null, chunks);
        assertSame(chunks.get(4), worked.get());
        assertTrue(out.isDone());
    }

    @Test
    void aStepThatCannotRunFailsTheFuture() {
        // no level: the step cannot start; 1.16 reported that through the future
        CompletableFuture<?> out = ChunkStatuses1165.generate(ChunkStatus.NOISE, null, null, null, null, c -> null, square());
        assertTrue(out.isCompletedExceptionally());
    }
}
