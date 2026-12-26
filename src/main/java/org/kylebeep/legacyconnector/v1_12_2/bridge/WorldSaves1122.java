package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.slf4j.LoggerFactory;

/**
 * {@code WorldProvider.onWorldSave}: 1.9 to 1.12.2's {@code WorldServer.saveLevel} asked the provider of every other loaded dimension whenever the overworld
 * was saved, before anything was written. A mod's provider puts what it keeps into {@code WorldInfo.setDimensionData} there.
 */
public final class WorldSaves1122 {
    private WorldSaves1122() {}

    public static void beforeSave(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || !LegacyMods.hasFamily("1.12.2")) return;
        for (ServerLevel other : level.getServer().getAllLevels()) {
            if (other != level) tell(World.mcc$get$provider(WorldBridge1122.wrap(other)));
        }
    }

    static void tell(WorldProvider provider) {
        if (provider == null) return;
        try {
            provider.onWorldSave();
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/WorldNotes").error("The world provider {} failed to save its data", provider.getClass().getName(), e);
        }
    }
}
