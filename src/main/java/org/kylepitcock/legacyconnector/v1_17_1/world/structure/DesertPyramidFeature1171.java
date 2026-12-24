package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import com.mojang.serialization.Codec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * 1.16's and 1.17's {@code DesertPyramidFeature} (forward stage A2): the constant of {@code StructureFeature} is the view of the game's desert pyramids as this
 * class; a mod's own subclass (or its start's subclass) is a desert pyramid structure of its own: the game's desert pyramid piece at the chunk's corner.
 */
public class DesertPyramidFeature1171 extends VanillaStructureFeature1171 {
    public DesertPyramidFeature1171(Codec<NoneFeatureConfiguration> codec) {
        super(codec, null);
    }

    DesertPyramidFeature1171(String name, String... structures) {
        super(NoneFeatureConfiguration.CODEC, name, structures);
    }

    @Override
    public StructureStartFactory1171<FeatureConfiguration> getStartFactory() {
        return new StructureStartFactory1171<>() {
            @Override
            public StructureStart1171<FeatureConfiguration> create(StructureFeature1171<FeatureConfiguration> feature, int chunkX, int chunkZ, BoundingBox box,
                    int references, long seed) {
                return new FeatureStart(feature, chunkX, chunkZ, box, references, seed);
            }
        };
    }

    /** 1.16's and 1.17's {@code DesertPyramidFeature.FeatureStart}. */
    public static class FeatureStart extends StructureStart1171<FeatureConfiguration> {
        public FeatureStart(StructureFeature1171<FeatureConfiguration> feature, int chunkX, int chunkZ, BoundingBox box, int references, long seed) {
            super(feature, chunkX, chunkZ, box, references, seed);
        }

        public FeatureStart(StructureFeature1171<FeatureConfiguration> feature, ChunkPos chunk, int references, long seed) {
            super(feature, chunk, references, seed);
        }

        /**
         * 1.16 declared this start's piece generation with {@code NoneFeatureConfiguration} (javac bridged the general form to it), so a mod calls or
         * overrides that form; the general form 1.21.1's layer calls hands on to it.
         */
        @Override
        public void generatePieces(RegistryAccess registries, ChunkGenerator generator, StructureTemplateManager templates, int chunkX, int chunkZ, Biome biome,
                FeatureConfiguration config) {
            generatePieces(registries, generator, templates, chunkX, chunkZ, biome,
                    config instanceof NoneFeatureConfiguration none ? none : NoneFeatureConfiguration.INSTANCE);
        }

        public void generatePieces(RegistryAccess registries, ChunkGenerator generator, StructureTemplateManager templates, int chunkX, int chunkZ, Biome biome,
                NoneFeatureConfiguration config) {
            this.pieces.add(new DesertPyramidPiece(this.random, chunkX * 16, chunkZ * 16));
            this.calculateBoundingBox();
        }
    }
}
