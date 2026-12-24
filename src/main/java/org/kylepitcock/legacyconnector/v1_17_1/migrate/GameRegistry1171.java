package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_20_1.net.minecraftforge.registries.RegistryManager;

/**
 * Forge 36/37's {@code GameRegistry} ({@code net.minecraftforge.fml.common.registry}, {@code fmllegacy} in Forge 37), which Forge 38 removed: its one
 * method looked a registry up by its entry class through the active registry manager, as {@code RegistryManager.ACTIVE.getRegistry(Class)} still
 * does in the layer (Registries1182.managerRegistry).
 */
public final class GameRegistry1171 {
    private GameRegistry1171() {
    }

    /** The registry whose entries are of {@code registryType}, or null when there is none (as Forge answered). */
    @SuppressWarnings("rawtypes")
    public static IForgeRegistry findRegistry(Class<?> registryType) {
        return org.kylepitcock.legacyconnector.v1_18_2.migrate.Registries1182.managerRegistry(RegistryManager.ACTIVE, registryType);
    }
}
