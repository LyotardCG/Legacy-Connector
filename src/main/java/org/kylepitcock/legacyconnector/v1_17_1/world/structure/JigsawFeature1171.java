package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.JigsawConfiguration1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.JigsawPlacement1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.PieceGenerator1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.PieceGeneratorSupplier1182;

/**
 * 1.16's and 1.17's {@code JigsawFeature} (forward stage A2): a structure assembled from a start pool by jigsaw blocks, at a fixed height or on the
 * surface (villages, outposts and bastions are made with it, and mods extend it for their own pool structures). The start assembles at the chunk's
 * corner through 1.21.1's jigsaw assembly ({@link JigsawPlacement1182}) in the generation context of the start being generated; 1.16 checked no
 * biome at the start's position, so neither does this. A start a mod builds and fills itself outside generation (a structure placed by an item) gets
 * a context made from the generator's level.
 */
public class JigsawFeature1171 extends StructureFeature1171<JigsawConfiguration1182> {
    private final int startY;
    private final boolean doExpansionHack;
    private final boolean projectStartToHeightmap;

    public JigsawFeature1171(Codec<JigsawConfiguration1182> codec, int startY, boolean doExpansionHack, boolean projectStartToHeightmap) {
        super(codec);
        this.startY = startY;
        this.doExpansionHack = doExpansionHack;
        this.projectStartToHeightmap = projectStartToHeightmap;
    }

    @Override
    public StructureStartFactory1171<JigsawConfiguration1182> getStartFactory() {
        return new StructureStartFactory1171<>() {
            @Override
            public StructureStart1171<JigsawConfiguration1182> create(StructureFeature1171<JigsawConfiguration1182> feature, int chunkX, int chunkZ,
                    BoundingBox box, int references, long seed) {
                return new FeatureStart(JigsawFeature1171.this, chunkX, chunkZ, box, references, seed);
            }
        };
    }

    /** 1.16's and 1.17's {@code JigsawFeature.FeatureStart}. */
    public static class FeatureStart extends NoiseAffectingStructureStart1171<JigsawConfiguration1182> {
        private final JigsawFeature1171 feature;

        /** 1.16's constructor. */
        public FeatureStart(JigsawFeature1171 feature, int chunkX, int chunkZ, BoundingBox box, int references, long seed) {
            super(feature, chunkX, chunkZ, box, references, seed);
            this.feature = feature;
        }

        /** 1.17's constructor (the feature typed as any structure feature, a jigsaw one). */
        public FeatureStart(StructureFeature1171<JigsawConfiguration1182> feature, ChunkPos chunk, int references, long seed) {
            super(feature, chunk, references, seed);
            this.feature = (JigsawFeature1171) feature;
        }

        @Override
        public void generatePieces(RegistryAccess registries, ChunkGenerator generator, StructureTemplateManager templates, int chunkX, int chunkZ, Biome biome,
                JigsawConfiguration1182 config) {
            ChunkPos chunk = new ChunkPos(chunkX, chunkZ);
            BlockPos pos = new BlockPos(chunk.getMinBlockX(), feature.startY, chunk.getMinBlockZ());
            assemble(registries, generator, templates, config, pos, chunk);
            this.calculateBoundingBox();
        }

        private void assemble(RegistryAccess registries, ChunkGenerator generator, StructureTemplateManager templates, JigsawConfiguration1182 config,
                BlockPos pos, ChunkPos chunk) {
            PieceGeneratorSupplier1182.Context<?> current = StructureFeature1171.CURRENT.get();
            Structure.GenerationContext generation = current != null && current.generation() != null ? current.generation()
                    : standalone(registries, generator, templates, chunk);
            PieceGeneratorSupplier1182.Context<JigsawConfiguration1182> context = new PieceGeneratorSupplier1182.Context<>(generator,
                    generation.biomeSource(), generation.seed(), chunk, config, generation.heightAccessor(), biomeAny -> true, templates, registries, generation);
            Optional<PieceGenerator1182<JigsawConfiguration1182>> made = JigsawPlacement1182.addPieces(context, null, pos, feature.doExpansionHack,
                    feature.projectStartToHeightmap);
            if (made.isEmpty()) return;
            StructurePiecesBuilder builder = new StructurePiecesBuilder();
            made.get().generatePieces(builder, null);
            builder.build().pieces().forEach(this::addPiece);
        }

        /** A generation context for a start filled outside world generation: the generator's level (or the overworld) and the chunk. */
        private static Structure.GenerationContext standalone(RegistryAccess registries, ChunkGenerator generator, StructureTemplateManager templates,
                ChunkPos chunk) {
            var level = org.kylepitcock.legacyconnector.v1_18_2.world.structure.Generators1182.levelOf(generator);
            long seed = level != null ? level.getSeed() : 0L;
            LevelHeightAccessor heights = level != null ? level : LevelHeightAccessor.create(generator.getMinY(), generator.getGenDepth());
            return new Structure.GenerationContext(registries, generator, generator.getBiomeSource(), VanillaStructureFeature1171.randomState(generator),
                    templates, seed, chunk, heights, biomeAny -> true);
        }
    }
}
