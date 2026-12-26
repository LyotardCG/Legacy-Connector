package org.kylebeep.legacyconnector.mixin;

import com.mojang.datafixers.util.Either;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyChunkStatus1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1's {@code ChunkStatus.generate(...)}, put back ({@code E} row) so a mod's injection into it has a target; the generation tasks call it
 * ({@link ChunkStatusTasksLegacy1201Mixin}). Applied before the mods' mixins (priority 100). It does no work of its own.
 * The stages themselves were lambdas, put back the same way: each does its 1.21.1 task ({@link LegacyChunkStatus1201.Stage}).
 */
@Mixin(value = ChunkStatus.class, priority = 100)
public abstract class ChunkStatusGenerateLegacy1201Mixin implements LegacyChunkStatus1201.Generates {
    @Override
    public CompletableFuture<?> generate(Executor executor, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates,
                                         ThreadedLevelLightEngine light, Function<?, ?> function, List<?> chunks) {
        return LegacyChunkStatus1201.DONE;
    }

    /** The stage's put-back, by status; null for a status 1.20.1 did nothing in or a mod's own. */
    @Override
    public CompletableFuture<?> lc$stage(Executor executor, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates, ThreadedLevelLightEngine light,
                                         List<ChunkAccess> chunks, ChunkAccess chunk) {
        ChunkStatus self = (ChunkStatus) (Object) this;
        if (self == ChunkStatus.STRUCTURE_STARTS) return lambda$static$2(self, executor, level, generator, templates, light, null, chunks, chunk);
        if (self == ChunkStatus.BIOMES) return lambda$static$6(self, executor, level, generator, templates, light, null, chunks, chunk);
        if (self == ChunkStatus.NOISE) return lambda$static$8(self, executor, level, generator, templates, light, null, chunks, chunk);
        if (self == ChunkStatus.INITIALIZE_LIGHT) return lambda$static$12(self, executor, level, generator, templates, light, null, chunks, chunk);
        if (self == ChunkStatus.LIGHT) return lambda$static$14(self, executor, level, generator, templates, light, null, chunks, chunk);
        if (self == ChunkStatus.STRUCTURE_REFERENCES) lambda$static$4(self, level, generator, chunks, chunk);
        if (self == ChunkStatus.SURFACE) lambda$static$9(self, level, generator, chunks, chunk);
        if (self == ChunkStatus.CARVERS) lambda$static$10(self, level, generator, chunks, chunk);
        if (self == ChunkStatus.FEATURES) lambda$static$11(self, level, generator, chunks, chunk);
        if (self == ChunkStatus.SPAWN) lambda$static$16(self, level, generator, chunks, chunk);
        return null;
    }

    /** Structure starts: 1.20.1's own calls, which mods wrap. */
    private static CompletableFuture<Either<ChunkAccess, ?>> lambda$static$2(ChunkStatus status, Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager templates, ThreadedLevelLightEngine light, Function<?, ?> function, List<ChunkAccess> chunks, ChunkAccess chunk) {
        LegacyChunkStatus1201.reached(chunks);
        if (level.getServer().getWorldData().worldGenOptions().generateStructures()) {
            generator.createStructures(level.registryAccess(), level.getChunkSource().getGeneratorState(), level.structureManager(), chunk, templates);
        }
        level.onStructureStartsAvailable(chunk);
        return CompletableFuture.completedFuture(Either.left(chunk));
    }

    /** Structure references. */
    private static void lambda$static$4(ChunkStatus status, ServerLevel level, ChunkGenerator generator, List<ChunkAccess> chunks, ChunkAccess chunk) {
        LegacyChunkStatus1201.run(chunks);
    }

    /** Biomes. */
    private static CompletableFuture<Either<ChunkAccess, ?>> lambda$static$6(ChunkStatus status, Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager templates, ThreadedLevelLightEngine light, Function<?, ?> function, List<ChunkAccess> chunks, ChunkAccess chunk) {
        return LegacyChunkStatus1201.either(LegacyChunkStatus1201.run(chunks));
    }

    /** Noise. */
    private static CompletableFuture<Either<ChunkAccess, ?>> lambda$static$8(ChunkStatus status, Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager templates, ThreadedLevelLightEngine light, Function<?, ?> function, List<ChunkAccess> chunks, ChunkAccess chunk) {
        return LegacyChunkStatus1201.either(LegacyChunkStatus1201.run(chunks));
    }

    /** Surface. */
    private static void lambda$static$9(ChunkStatus status, ServerLevel level, ChunkGenerator generator, List<ChunkAccess> chunks, ChunkAccess chunk) {
        LegacyChunkStatus1201.run(chunks);
    }

    /** Carvers. */
    private static void lambda$static$10(ChunkStatus status, ServerLevel level, ChunkGenerator generator, List<ChunkAccess> chunks, ChunkAccess chunk) {
        LegacyChunkStatus1201.run(chunks);
    }

    /** Features. */
    private static void lambda$static$11(ChunkStatus status, ServerLevel level, ChunkGenerator generator, List<ChunkAccess> chunks, ChunkAccess chunk) {
        LegacyChunkStatus1201.run(chunks);
    }

    /** Initialize light. */
    private static CompletableFuture<Either<ChunkAccess, ?>> lambda$static$12(ChunkStatus status, Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager templates, ThreadedLevelLightEngine light, Function<?, ?> function, List<ChunkAccess> chunks, ChunkAccess chunk) {
        return LegacyChunkStatus1201.either(LegacyChunkStatus1201.run(chunks));
    }

    /** Light. */
    private static CompletableFuture<Either<ChunkAccess, ?>> lambda$static$14(ChunkStatus status, Executor executor, ServerLevel level, ChunkGenerator generator,
            StructureTemplateManager templates, ThreadedLevelLightEngine light, Function<?, ?> function, List<ChunkAccess> chunks, ChunkAccess chunk) {
        return LegacyChunkStatus1201.either(LegacyChunkStatus1201.run(chunks));
    }

    /** Spawn. */
    private static void lambda$static$16(ChunkStatus status, ServerLevel level, ChunkGenerator generator, List<ChunkAccess> chunks, ChunkAccess chunk) {
        LegacyChunkStatus1201.run(chunks);
    }
}
