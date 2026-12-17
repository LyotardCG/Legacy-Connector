package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

/**
 * Forge 36's {@code ForgeWorldType}: a world type for the create-world screen, made from a chunk generator factory and registered in Forge's world type
 * registry. NeoForge 1.21.1 has no such registry (world presets are data, and a preset's generator must have a codec), so a mod's world type is kept
 * but not offered: the mod loads, the world type does not appear.
 */
public class ForgeWorldType1165 {
    private final IBasicChunkGeneratorFactory factory;

    public ForgeWorldType1165(IBasicChunkGeneratorFactory factory) {
        this.factory = factory;
    }

    public IBasicChunkGeneratorFactory factory() {
        return factory;
    }

    public String getTranslationKey() {
        return "generator.legacyconnector.forge_world_type";
    }

    /** Forge 36's {@code ForgeWorldType.IBasicChunkGeneratorFactory}. */
    @FunctionalInterface
    public interface IBasicChunkGeneratorFactory {
        ChunkGenerator createChunkGenerator(Registry<Biome> biomes, Registry<NoiseGeneratorSettings> settings, long seed);
    }
}
