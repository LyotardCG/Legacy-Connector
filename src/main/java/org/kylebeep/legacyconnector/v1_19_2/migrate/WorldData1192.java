package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.WorldLoader;

/**
 * What {@code WorldLoader.WorldDataSupplier.get} answered in 1.19-1.19.2 (read in the 1.19.2 client): the world data and all registries, those of the
 * data packs included, right before {@code WorldLoader.load} loads the server's resources with them. A coremod patch that hands that pair to a hook
 * of its own (a hook that adds to a registry's entries) calls this in 1.21.1's {@code load}, at the same point: the loader's coremod guard puts the call in
 * ({@code JsCoremods1201}, {@code lcWorldData}). 1.21.1's supplier only answers the dimensions; the layered access already holds them and the rest.
 */
public final class WorldData1192 {
    private WorldData1192() {}

    public static Pair<Object, RegistryAccess.Frozen> loaded(WorldLoader.DataLoadOutput<?> output, LayeredRegistryAccess<RegistryLayer> registries) {
        return Pair.of(output.cookie(), registries.compositeAccess());
    }
}
