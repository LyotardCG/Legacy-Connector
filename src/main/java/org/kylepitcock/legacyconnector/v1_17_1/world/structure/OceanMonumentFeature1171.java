package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.ConfiguredStructureFeature1182;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * 1.16's and 1.17's {@code OceanMonumentFeature} (forward stage A2). {@code StructureFeature.OCEAN_MONUMENT} is the view of the game's monuments as
 * this class (a mod's {@code instanceof} holds); a mod's own subclass is a monument structure of its own, placed as 1.16 placed one: every biome within
 * 16 blocks of the chunk's centre at sea level is one of the structure's, every biome within 29 is an ocean or a river, and the start is the
 * game's monument building, centred on the chunk. Its area spawns guardians (1.16's list). Read back from a chunk, its rooms are built again
 * ({@link #afterLoad}), as 1.16's start did before it placed.
 */
public class OceanMonumentFeature1171 extends VanillaStructureFeature1171 {
    private static final Supplier<List<MobSpawnSettings.SpawnerData>> MONUMENT_ENEMIES =
            Suppliers.memoize(() -> List.of(new MobSpawnSettings.SpawnerData(EntityType.GUARDIAN, 1, 2, 4)));

    public OceanMonumentFeature1171(Codec<NoneFeatureConfiguration> codec) {
        super(codec, null);
    }

    OceanMonumentFeature1171(String name, String... structures) {
        super(NoneFeatureConfiguration.CODEC, name, structures);
    }

    @Override
    protected boolean linearSeparation() {
        return false;
    }

    @Override
    protected boolean isFeatureChunk(ChunkGenerator generator, BiomeSource biomeSource, long seed, WorldgenRandom random, int chunkX, int chunkZ,
            Biome biome, ChunkPos potential, FeatureConfiguration config) {
        int x = chunkX * 16 + 9;
        int z = chunkZ * 16 + 9;
        for (Holder<Biome> near : biomesWithin(biomeSource, generator, x, generator.getSeaLevel(), z, 16)) {
            if (!validStart(near)) return false;
        }
        for (Holder<Biome> around : biomesWithin(biomeSource, generator, x, generator.getSeaLevel(), z, 29)) {
            if (!oceanOrRiver(around)) return false;
        }
        return true;
    }

    @Override
    public StructureStartFactory1171<FeatureConfiguration> getStartFactory() {
        return new StructureStartFactory1171<>() {
            @Override
            public StructureStart1171<FeatureConfiguration> create(StructureFeature1171<FeatureConfiguration> feature, int chunkX, int chunkZ, BoundingBox box,
                    int references, long seed) {
                return new OceanMonumentStart(feature, chunkX, chunkZ, box, references, seed);
            }
        };
    }

    @Override
    public List<MobSpawnSettings.SpawnerData> getSpecialEnemies() {
        return MONUMENT_ENEMIES.get();
    }

    /** 1.16's and 1.17's {@code OceanMonumentFeature.OceanMonumentStart}: the monument building, 29 blocks west and north of the chunk's corner. */
    /**
     * A start read back from a chunk: a mod's own monument (a structure of this class) gets its rooms built again from the building's corner and
     * orientation and the world seed, through 1.21.1's {@code OceanMonumentStructure.regeneratePiecesAfterLoad}; any other start is returned as is.
     */
    public static StructureStart afterLoad(StructureStart start, long seed) {
        if (start == null || !start.isValid() || !(start.getStructure() instanceof ConfiguredStructureFeature1182<?> configured)
                || !(configured.feature instanceof OceanMonumentFeature1171)) {
            return start;
        }
        PiecesContainer rebuilt = OceanMonumentStructure.regeneratePiecesAfterLoad(start.getChunkPos(), seed, new PiecesContainer(start.getPieces()));
        return new StructureStart(start.getStructure(), start.getChunkPos(), start.getReferences(), rebuilt);
    }

    public static class OceanMonumentStart extends StructureStart1171<FeatureConfiguration> {
        private boolean isCreated;

        public OceanMonumentStart(StructureFeature1171<FeatureConfiguration> feature, int chunkX, int chunkZ, BoundingBox box, int references, long seed) {
            super(feature, chunkX, chunkZ, box, references, seed);
        }

        public OceanMonumentStart(StructureFeature1171<FeatureConfiguration> feature, ChunkPos chunk, int references, long seed) {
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
            generatePieces(chunkX, chunkZ);
        }

        private void generatePieces(int chunkX, int chunkZ) {
            int x = chunkX * 16 - 29;
            int z = chunkZ * 16 - 29;
            Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(this.random);
            this.pieces.add(new OceanMonumentPieces.MonumentBuilding(this.random, x, z, direction));
            this.calculateBoundingBox();
            this.isCreated = true;
        }

        /** 1.16: a start read back without its pieces builds them again before it places them. */
        @Override
        public void placeInChunk(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, java.util.Random random, BoundingBox box,
                ChunkPos chunk) {
            if (!this.isCreated) {
                this.pieces.clear();
                this.generatePieces(this.getChunkX(), this.getChunkZ());
            }
            super.placeInChunk(level, structures, generator, random, box, chunk);
        }
    }
}
