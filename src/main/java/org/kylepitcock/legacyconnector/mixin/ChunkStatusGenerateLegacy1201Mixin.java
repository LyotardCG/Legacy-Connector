package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyChunkStatus1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1's {@code ChunkStatus.generate(...)}, put back ({@code E} row) so a mod's injection into it has a target; the generation tasks call it
 * ({@link ChunkStatusTasksLegacy1201Mixin}). Applied before the mods' mixins (priority 100). It does no work of its own.
 */
@Mixin(value = ChunkStatus.class, priority = 100)
public abstract class ChunkStatusGenerateLegacy1201Mixin implements LegacyChunkStatus1201.Generates {
    @Override
    public CompletableFuture<?> generate(Executor executor, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates,
                                         ThreadedLevelLightEngine light, Function<?, ?> function, List<?> chunks) {
        return LegacyChunkStatus1201.DONE;
    }
}
