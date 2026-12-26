package legacyconnector.v1_12_2.zone.rong.mixinbooter.service;

import legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader;

/**
 * MixinBooter's early mod list: mixin plugins and connectors ask it which mods are there before the game has a mod list. MixinBooter read the
 * ids out of the jars; the layer knows them from its own scan of the same jars. Mods that a modern one stands in for count as present, as they
 * do for {@code Loader.isModLoaded}, so a mod gets one answer from both.
 */
public final class ModDiscoverer {
    private ModDiscoverer() {}

    public static boolean isModPresent(String modId) {
        return modId != null && Loader.isModLoaded(modId);
    }
}
