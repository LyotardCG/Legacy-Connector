package org.kylepitcock.legacyconnector.v1_18_2.world.structure;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Minecraft 1.18.2's {@code PieceGenerator}: adds a structure's pieces to the builder of its start. */
@FunctionalInterface
public interface PieceGenerator1182<C extends FeatureConfiguration> {
    void generatePieces(StructurePiecesBuilder builder, Context<C> context);

    /** 1.18.2's context record (same components and accessors). */
    record Context<C extends FeatureConfiguration>(C config, ChunkGenerator chunkGenerator, StructureTemplateManager structureManager, ChunkPos chunkPos,
            LevelHeightAccessor heightAccessor, WorldgenRandom random, long seed) {
    }
}
