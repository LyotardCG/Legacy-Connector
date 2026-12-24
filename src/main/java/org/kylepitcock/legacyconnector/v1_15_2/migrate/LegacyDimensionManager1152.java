package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * Forge 1.15's {@code DimensionManager} (Forge 1.16 removed it: dimensions are data driven). The level lookups answer the server's level of the type;
 * 1.21.1 keeps every dimension loaded, so the unload controls have nothing to do. Registering a mod dimension ({@code registerDimension} with a
 * {@code ModDimension}) is not translated: such a dimension needs a data pack dimension, which the 1.15 layer does not generate yet.
 */
public final class LegacyDimensionManager1152 {
    private LegacyDimensionManager1152() {}

    /** {@code DimensionManager.getWorld(server, type, resetUnloadDelay, forceLoad)}: the level of the type (null when the server has none). */
    public static ServerLevel getWorld(MinecraftServer server, LegacyDimensionType1152 type, boolean resetUnloadDelay, boolean forceLoad) {
        return Dims1152.getLevel(server, type);
    }

    /** {@code DimensionManager.keepLoaded(type, keep)}: every level stays loaded in 1.21.1. */
    public static void keepLoaded(LegacyDimensionType1152 type, boolean keep) {}

    /** {@code DimensionManager.keepLoaded(type)}. */
    public static void keepLoaded(LegacyDimensionType1152 type) {}

    /** {@code DimensionManager.isKeepLoaded(type)}. */
    public static boolean isKeepLoaded(LegacyDimensionType1152 type) {
        return true;
    }

    /** {@code DimensionManager.unloadWorld(level)}: not done (1.21.1 levels live as long as the server). */
    public static void unloadWorld(ServerLevel level) {}
}
