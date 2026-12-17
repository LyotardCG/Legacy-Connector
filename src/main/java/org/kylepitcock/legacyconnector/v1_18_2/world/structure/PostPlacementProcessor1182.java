package org.kylepitcock.legacyconnector.v1_18_2.world.structure;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** Minecraft 1.18.2's {@code PostPlacementProcessor}: runs after a structure placed its pieces in a chunk (1.19: {@code Structure.afterPlace}). */
@FunctionalInterface
public interface PostPlacementProcessor1182 {
    PostPlacementProcessor1182 NONE = (level, structures, generator, random, box, chunk, pieces) -> {
    };

    void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk,
            PiecesContainer pieces);
}
