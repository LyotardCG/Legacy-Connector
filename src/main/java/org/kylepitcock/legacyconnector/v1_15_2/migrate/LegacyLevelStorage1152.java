package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.io.File;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Minecraft 1.15's {@code LevelStorage} (MCP {@code SaveHandler}; 1.16 replaced it by {@code LevelStorageSource.LevelStorageAccess}, which a server
 * keeps private): a level's save folder as mods read it ({@code world.getSaveHandler().getWorldDirectory()}, where they keep their own data files).
 */
public class LegacyLevelStorage1152 {
    private final MinecraftServer server;

    public LegacyLevelStorage1152(MinecraftServer server) {
        this.server = server;
    }

    /** {@code level.getLevelStorage()}: the storage of the level's server (null on a client level, which had none worth reading either). */
    public static LegacyLevelStorage1152 of(Level level) {
        MinecraftServer server = level.getServer();
        return server == null ? null : new LegacyLevelStorage1152(server);
    }

    /** The world's save folder (1.15 {@code getFolder()}, MCP {@code getWorldDirectory()}). */
    public File getFolder() {
        return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toFile();
    }

    /** The world's folder name. */
    public String getLevelId() {
        return getFolder().getName();
    }

    /** 1.15 {@code getStructureManager()}: the server's structure templates. */
    public net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager getStructureManager() {
        return server.getStructureManager();
    }

    /** 1.15 {@code getFixerUpper()}. */
    public com.mojang.datafixers.DataFixer getFixerUpper() {
        return server.getFixerUpper();
    }
}
