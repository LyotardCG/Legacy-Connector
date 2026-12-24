package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.Random;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;

/**
 * Forward stage A1 (1.16.5), natural spawning: the 1.16 shapes of {@code NaturalSpawner} members a mod's chunk generator or spawn rules call. 1.18 took
 * the biome as a holder, the chunk as a {@code ChunkPos} and a {@code RandomSource}; the game's own spawner runs with them.
 */
public final class Spawners1165 {
    /** 1.16's {@code NaturalSpawner.MAGIC_NUMBER} (17 squared: the chunks around a player that count towards the mob cap). */
    private static final int MAGIC_NUMBER = 289;

    private Spawners1165() {}

    /**
     * 1.16 {@code NaturalSpawner.spawnMobsForChunkGeneration(level, biome, chunkX, chunkZ, random)}: the creatures a new chunk starts with, from the
     * biome's spawn settings (the game's own pass, with the biome's registered holder).
     */
    public static void spawnMobsForChunkGeneration(ServerLevelAccessor level, Biome biome, int chunkX, int chunkZ, Random random) {
        NaturalSpawner.spawnMobsForChunkGeneration(level, Biomes1165.holder(biome), new ChunkPos(chunkX, chunkZ), Random1182.source(random));
    }

    /**
     * 1.16 {@code SpawnState.canSpawnForCategory(category)}: whether the category is under its world-wide cap (1.18 added a per-player local cap
     * beside it, asked separately): its count is below its per-chunk maximum times the spawnable chunks over 17 squared.
     */
    public static boolean canSpawnForCategory(NaturalSpawner.SpawnState state, MobCategory category) {
        int cap = category.getMaxInstancesPerChunk() * state.getSpawnableChunkCount() / MAGIC_NUMBER;
        return state.getMobCategoryCounts().getInt(category) < cap;
    }
}
