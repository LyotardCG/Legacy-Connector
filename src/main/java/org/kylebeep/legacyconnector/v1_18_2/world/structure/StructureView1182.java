package org.kylebeep.legacyconnector.v1_18_2.world.structure;

import java.util.Optional;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/**
 * A 1.21.1 structure that is no 1.18.2 configured structure (vanilla's villages, a native mod's), as the {@code ConfiguredStructureFeature} a 1.18.2 mod
 * reads from a {@code StructureStart}: in 1.18.2 every start had one. It answers and does what the structure does, equals it, and the registry calls of
 * 1.18.2 code ({@link Structures1182#registryKey}) take it for the structure, so a mod that looks up its id (Quark's chest of the village's wood) finds it.
 */
public final class StructureView1182 extends ConfiguredStructureFeature1182<FeatureConfiguration> {
    private final Structure structure;

    @SuppressWarnings("unchecked")
    StructureView1182(Structure structure) {
        super((StructureFeature1182<FeatureConfiguration>) Structures1182.feature(structure.type()), Structures1182.configOf(structure),
                new StructureSettings(structure.biomes(), structure.spawnOverrides(), structure.step(), structure.terrainAdaptation()));
        this.structure = structure;
    }

    /** The 1.21.1 structure. */
    public Structure structure() {
        return structure;
    }

    @Override
    public GenerationStep.Decoration step() {
        return structure.step();
    }

    @Override
    public StructureType<?> type() {
        return structure.type();
    }

    @Override
    public Optional<GenerationStub> findValidGenerationPoint(GenerationContext context) {
        return structure.findValidGenerationPoint(context);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return structure.findValidGenerationPoint(context);
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk,
            PiecesContainer pieces) {
        structure.afterPlace(level, structures, generator, random, box, chunk, pieces);
    }

    /** A map keyed by structures (a chunk's starts) finds the structure's entry with its view. */
    @Override
    public boolean equals(Object other) {
        return other == structure || other instanceof StructureView1182 view && view.structure == structure;
    }

    @Override
    public int hashCode() {
        return structure.hashCode();
    }
}
