package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The chunk map's generation context (level, generator, structure templates, light engine), for 1.16 chunk status tasks. */
@Mixin(ChunkMap.class)
public interface ChunkMapWorldGenContextAccess {
    @Accessor("worldGenContext")
    net.minecraft.world.level.chunk.status.WorldGenContext legacyconnector$worldGenContext();
}
