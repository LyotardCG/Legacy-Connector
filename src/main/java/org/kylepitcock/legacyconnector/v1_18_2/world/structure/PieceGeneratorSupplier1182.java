package org.kylepitcock.legacyconnector.v1_18_2.world.structure;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Minecraft 1.18.2's {@code PieceGeneratorSupplier}: a structure decides from the chunk whether it starts there and answers the generator of its pieces
 * (1.19 folded both into {@code Structure.findGenerationPoint}). {@link ConfiguredStructureFeature1182} asks it.
 */
@FunctionalInterface
public interface PieceGeneratorSupplier1182<C extends FeatureConfiguration> {
    Optional<PieceGenerator1182<C>> createGenerator(Context<C> context);

    /** {@code PieceGeneratorSupplier.simple(predicate, generator)}. */
    static <C extends FeatureConfiguration> PieceGeneratorSupplier1182<C> simple(Predicate<Context<C>> predicate, PieceGenerator1182<C> generator) {
        Optional<PieceGenerator1182<C>> answer = Optional.of(generator);
        return context -> predicate.test(context) ? answer : Optional.empty();
    }

    /** {@code PieceGeneratorSupplier.checkForBiomeOnTop(types)}. */
    static <C extends FeatureConfiguration> Predicate<Context<C>> checkForBiomeOnTop(Heightmap.Types types) {
        return context -> context.validBiomeOnTop(types);
    }

    /**
     * 1.18.2's context record (same components and accessors). {@code generation} is the 1.21.1 context it was made from (null when a mod made one
     * itself): the random state and the jigsaw assembly ({@link JigsawPlacement1182}) read it.
     */
    record Context<C extends FeatureConfiguration>(ChunkGenerator chunkGenerator, BiomeSource biomeSource, long seed, ChunkPos chunkPos, C config,
            LevelHeightAccessor heightAccessor, Predicate<Holder<Biome>> validBiome, StructureTemplateManager structureManager, RegistryAccess registryAccess,
            Structure.GenerationContext generation) {

        public Context(ChunkGenerator chunkGenerator, BiomeSource biomeSource, long seed, ChunkPos chunkPos, C config, LevelHeightAccessor heightAccessor,
                Predicate<Holder<Biome>> validBiome, StructureTemplateManager structureManager, RegistryAccess registryAccess) {
            this(chunkGenerator, biomeSource, seed, chunkPos, config, heightAccessor, validBiome, structureManager, registryAccess, null);
        }

        RandomState randomState() {
            return generation != null ? generation.randomState() : Generators1182.randomState(chunkGenerator);
        }

        /** Whether the biome at the surface of the chunk's middle is one the structure may start in. */
        public boolean validBiomeOnTop(Heightmap.Types types) {
            int x = chunkPos.getMiddleBlockX();
            int z = chunkPos.getMiddleBlockZ();
            RandomState state = randomState();
            int y = chunkGenerator.getFirstOccupiedHeight(x, z, types, heightAccessor, state);
            Holder<Biome> biome = biomeSource.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), state.sampler());
            return validBiome.test(biome);
        }

        /** The surface heights at the four corners of a box of {@code width} x {@code depth} from ({@code x}, {@code z}). */
        public int[] getCornerHeights(int x, int width, int z, int depth) {
            RandomState state = randomState();
            return new int[] {
                chunkGenerator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, state),
                chunkGenerator.getFirstOccupiedHeight(x, z + depth, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, state),
                chunkGenerator.getFirstOccupiedHeight(x + width, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, state),
                chunkGenerator.getFirstOccupiedHeight(x + width, z + depth, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, state)
            };
        }

        /** The lowest corner height of a box of {@code width} x {@code depth} at the chunk's start. */
        public int getLowestY(int width, int depth) {
            int x = chunkPos.getMinBlockX();
            int z = chunkPos.getMinBlockZ();
            int[] corners = getCornerHeights(x, width, z, depth);
            return Math.min(Math.min(corners[0], corners[1]), Math.min(corners[2], corners[3]));
        }
    }
}
