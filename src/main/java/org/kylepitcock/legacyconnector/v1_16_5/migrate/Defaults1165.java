package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.io.File;
import java.nio.file.Path;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.RemovedCalls1201;

/**
 * Arguments that 1.17+ constructors added and 1.16 callers do not give, filled with what 1.16 meant.
 */
public final class Defaults1165 {
    private Defaults1165() {}

    /** {@code new ChunkStorage(folder, fixer, sync)}: 1.21.1 also takes what the region stores, used only for logging and profiling. */
    public static RegionStorageInfo regionInfo(File folder) {
        return RemovedCalls1201.regionInfo(folder.toPath());
    }

    public static Path path(File folder) {
        return folder.toPath();
    }

    /**
     * {@code new ItemArgument()}: 1.16 parsed against the one global item registry with every item available. 1.21.1 parses through a command
     * build context: the server's registries when one runs, else the built-in ones, with every feature flag (1.16 had none).
     */
    public static CommandBuildContext itemContext() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        HolderLookup.Provider registries = server != null ? server.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        return CommandBuildContext.simple(registries, FeatureFlags.REGISTRY.allFlags());
    }
}
