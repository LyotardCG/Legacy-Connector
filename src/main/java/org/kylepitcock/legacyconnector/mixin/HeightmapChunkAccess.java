package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The chunk a heightmap belongs to, for its minimum height ({@code Heightmaps1165}: 1.16's empty column read 0). */
@Mixin(Heightmap.class)
public interface HeightmapChunkAccess {
    @Accessor("chunk")
    ChunkAccess legacyconnector$chunk();
}
