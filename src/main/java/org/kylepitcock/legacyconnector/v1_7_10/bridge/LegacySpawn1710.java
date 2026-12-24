package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.ChunkPosition;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import legacyconnector.v1_7_10.net.minecraft.world.storage.WorldInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The first spawn point of an overworld that a legacy world type shapes: 1.7.10's {@code WorldServer.createSpawnPosition}.
 * The world type's chunk manager picks a column in one of its spawn biomes ({@code findBiomePosition(0, 0, 256,
 * getBiomesToSpawnIn(), new Random(seed))}, which such types override). The search then walks from there until the
 * world provider accepts the column ({@code canCoordinateBeSpawn}: grass on top in the overworld), at most 1,000 steps.
 * The modern spawn search follows the climate sampler. A world type with its own terrain generator has no relation to
 * that sampler, and a type that only places biomes keeps its own spawn biomes, so neither would get the type's spawn.
 * Plain worlds (no legacy world type) keep the modern search.
 */
public final class LegacySpawn1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Spawn");

    private LegacySpawn1710() {}

    /**
     * Runs after the mods' own {@code WorldEvent.CreateSpawnPosition} and sets the spawn when the overworld belongs to a legacy
     * world type; true when it did, so the caller cancels the modern search. Any failure leaves the modern search in charge.
     */
    public static boolean create(ServerLevel level, ServerLevelData data) {
        if (level.dimension() != Level.OVERWORLD) return false;
        WorldType type = WorldInfo.mcc$overworldType;
        if (type == null || type == WorldType.DEFAULT || !LegacyWorldPresets.modTypes().contains(type)) return false;
        try {
            World world = World.mcc$wrap(level);
            WorldProvider provider = World.mcc$get$provider(world);
            WorldChunkManager manager = provider.worldChunkMgr != null ? provider.worldChunkMgr : type.getChunkManager(world);
            if (manager == null) return false;
            List<?> spawnBiomes = manager.getBiomesToSpawnIn();
            int[] xz = Search.choose(level.getSeed(), (x, z, range, random) -> {
                ChunkPosition p = manager.findBiomePosition(x, z, range, spawnBiomes, random);
                return p == null ? null : new int[] {p.chunkPosX, p.chunkPosZ};
            }, provider::canCoordinateBeSpawn);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, xz[0], xz[1]);
            BlockPos spawn = new BlockPos(xz[0], y, xz[1]);
            data.setSpawn(spawn, 0.0F);
            // the modern search placed the bonus chest after the spawn; the canceled search does not, so it is placed here
            var server = level.getServer();
            if (server != null && server.getWorldData().worldGenOptions().generateBonusChest()) {
                level.registryAccess().registry(Registries.CONFIGURED_FEATURE)
                        .flatMap(r -> r.getHolder(MiscOverworldFeatures.BONUS_CHEST))
                        .ifPresent(h -> h.value().place(level, level.getChunkSource().getGenerator(), level.random, spawn));
            }
            LOG.info("World type {}: spawn at {} {} {}, chosen by its biome provider", type.getWorldTypeName(), spawn.getX(), spawn.getY(), spawn.getZ());
            return true;
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("World type {}: its spawn search failed; the modern spawn search is used: {}", type.getWorldTypeName(), e.toString());
            return false;
        }
    }

    /** The search itself, free of game types (unit tested). */
    static final class Search {
        private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Spawn");

        private Search() {}

        /** The biome provider's pick: a column {x, z}, or null when no spawn biome is in range. */
        interface BiomePosition {
            int[] find(int x, int z, int range, Random random);
        }

        interface Column {
            boolean canSpawn(int x, int z);
        }

        /** {x, z} as 1.7.10 chose it: one random of the world seed serves the biome pick and then the walk. */
        static int[] choose(long seed, BiomePosition biomes, Column column) {
            Random random = new Random(seed);
            int[] found = biomes.find(0, 0, 256, random);
            int x = 0;
            int z = 0;
            if (found != null) {
                x = found[0];
                z = found[1];
            } else {
                LOG.warn("Unable to find spawn biome");
            }
            int tries = 0;
            while (!column.canSpawn(x, z)) {
                x += random.nextInt(64) - random.nextInt(64);
                z += random.nextInt(64) - random.nextInt(64);
                if (++tries == 1000) break;
            }
            return new int[] {x, z};
        }
    }
}
