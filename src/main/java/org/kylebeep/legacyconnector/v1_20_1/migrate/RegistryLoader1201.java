package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.resources.ResourceManager;

/** 1.20.1's {@code RegistryDataLoader.Loader}: fills one new registry from the packs (a private record in 1.21.1). */
@FunctionalInterface
public interface RegistryLoader1201 {
    void load(ResourceManager resources, RegistryOps.RegistryInfoLookup context);
}
