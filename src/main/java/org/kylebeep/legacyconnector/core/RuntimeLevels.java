package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.concurrent.Executor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.WorldData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;

/** Adds a level to a running server, built the way {@code MinecraftServer.createLevels} builds every level but the overworld. */
public final class RuntimeLevels {
    private static final ChunkProgressListener NO_PROGRESS = new ChunkProgressListener() {
        @Override
        public void updateSpawnPos(ChunkPos center) {
        }

        @Override
        public void onStatusChange(ChunkPos pos, ChunkStatus status) {
        }

        @Override
        public void start() {
        }

        @Override
        public void stop() {
        }
    };

    private RuntimeLevels() {}

    public static ServerLevel add(MinecraftServer server, ResourceKey<Level> key, LevelStem stem) throws ReflectiveOperationException {
        WorldData worldData = server.getWorldData();
        ServerLevel overworld = server.overworld();
        ServerLevel level = new ServerLevel(server, (Executor) field(server, "executor"),
                (LevelStorageSource.LevelStorageAccess) field(server, "storageSource"), new DerivedLevelData(worldData, worldData.overworldData()),
                key, stem, NO_PROGRESS, worldData.isDebugWorld(),
                BiomeManager.obfuscateSeed(worldData.worldGenOptions().seed()), List.of(), false, overworld.getRandomSequences());
        // the server sets the overworld's border last, and its listeners pass it on; a level made later only hears of the next change
        level.getWorldBorder().applySettings(overworld.getWorldBorder().createSettings());
        overworld.getWorldBorder().addListener(new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder()));
        server.forgeGetWorldMap().put(key, level);
        server.markWorldsDirty();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
        // the server set the spawn types of the levels it had when it started
        level.setSpawnSettings(server.isSpawningMonsters(), server.isSpawningAnimals());
        org.kylebeep.legacyconnector.v1_7_10.dimension.DimensionTime1710.spawnTypes(level, server.isSpawningMonsters(), server.isSpawningAnimals());
        org.kylebeep.legacyconnector.v1_12_2.dimension.DimensionTime1122.spawnTypes(level, server.isSpawningMonsters(), server.isSpawningAnimals());
        return level;
    }

    /** Takes back what {@link #add} (or the server) hung on the overworld's border for this level. */
    static void forgetBorder(ServerLevel overworld, ServerLevel level) throws ReflectiveOperationException {
        var listeners = net.minecraft.world.level.border.WorldBorder.class.getDeclaredField("listeners");
        listeners.setAccessible(true);
        var target = BorderChangeListener.DelegateBorderChangeListener.class.getDeclaredField("worldBorder");
        target.setAccessible(true);
        for (Object listener : List.copyOf((List<?>) listeners.get(overworld.getWorldBorder()))) {
            if (listener instanceof BorderChangeListener.DelegateBorderChangeListener d && target.get(d) == level.getWorldBorder()) {
                overworld.getWorldBorder().removeListener(d);
            }
        }
    }

    /** The open world's folder. */
    public static LevelStorageSource.LevelStorageAccess storage(MinecraftServer server) {
        try {
            return (LevelStorageSource.LevelStorageAccess) field(server, "storageSource");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static Object field(MinecraftServer server, String name) throws ReflectiveOperationException {
        var f = MinecraftServer.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(server);
    }
}
