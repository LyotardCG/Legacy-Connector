package org.kylepitcock.legacyconnector.v1_18_2.world;

import java.lang.reflect.Field;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.ConstructedBeardifier1192;

/**
 * Forward stage B (1.18.2 to 1.19.2): chunk generator members 1.19 removed when the world seed moved out of the generators into the level's
 * {@code RandomState}. A 1.18.2 generator was made for one seed (the world's, through its codec) and copied for another ({@code withSeed}); a 1.21.1
 * generator is the same for every seed, so the seed a 1.18.2 generator held is the world seed, read from the running server.
 */
public final class ChunkGenerators1182 {
    private ChunkGenerators1182() {
    }

    /**
     * {@code new NoiseBasedChunkGenerator(structureSets, noises, biomeSource, seed, settings)} (1.18.2): 1.19.3 takes the biome source and the settings;
     * the structure sets come from the world's registry and the noises and seed from its random state.
     */
    public static NoiseBasedChunkGenerator noiseGenerator(Registry<?> structureSets, Registry<?> noises, BiomeSource biomeSource, long seed,
            Holder<NoiseGeneratorSettings> settings) {
        return new NoiseBasedChunkGenerator(biomeSource, settings);
    }

    /** {@code generator.seed} and {@code ringPlacementSeed} (1.18.2): the world seed, or 0 before a world runs. */
    public static long seed(ChunkGenerator generator) {
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? 0L : server.getWorldData().worldGenOptions().seed();
    }

    /** {@code generator.withSeed(seed)} (1.18.2): the generator itself, which 1.21.1 runs with each world's own seed. */
    public static ChunkGenerator withSeed(ChunkGenerator generator, long seed) {
        return generator;
    }

    /** {@code noiseGenerator.defaultBlock} (1.18.2 field): the settings' default block. */
    public static BlockState defaultBlock(NoiseBasedChunkGenerator generator) {
        return generator.generatorSettings().value().defaultBlock();
    }

    private static volatile Field fluidPicker;

    /** {@code noiseGenerator.globalFluidPicker} (1.18.2: the picker; 1.21.1: a memoized supplier of it). */
    @SuppressWarnings("unchecked")
    public static Aquifer.FluidPicker globalFluidPicker(NoiseBasedChunkGenerator generator) {
        try {
            Field f = fluidPicker;
            if (f == null) {
                f = NoiseBasedChunkGenerator.class.getDeclaredField("globalFluidPicker");
                f.setAccessible(true);
                fluidPicker = f;
            }
            return ((Supplier<Aquifer.FluidPicker>) f.get(generator)).get();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("NoiseBasedChunkGenerator.globalFluidPicker not readable", e);
        }
    }

    /**
     * {@code new Beardifier(structureManager, chunk)} (1.18.2): the factory 1.19 replaced it with, then the old constructor's tail
     * ({@link ConstructedBeardifier1192}), where mods' injections into that constructor run.
     */
    public static Beardifier beardifier(StructureManager structureManager, ChunkAccess chunk) {
        Beardifier beardifier = Beardifier.forStructuresInChunk(structureManager, chunk.getPos());
        if (beardifier instanceof ConstructedBeardifier1192 constructed) constructed.lc$constructed(structureManager, chunk);
        return beardifier;
    }
}
