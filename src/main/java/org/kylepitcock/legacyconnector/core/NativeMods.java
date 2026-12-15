package org.kylepitcock.legacyconnector.core;

import net.minecraftforge.fml.ModList;

/**
 * Whether a modern mod is installed. {@link ModList#isLoaded} cannot tell: a hosted legacy mod keeps its own id (1.7.10 Forestry is
 * "forestry", 1.12.2 CraftTweaker "crafttweaker"), so an integration meant for the modern mod of that id would start against the
 * legacy one and link to classes that are not there. Translated jars carry {@code LegacyConnector-Legacy-Version} in their manifest.
 */
public final class NativeMods {
    private NativeMods() {}

    /** The mod is loaded, from a jar that is not a translated legacy one. */
    public static boolean isLoaded(String modId) {
        try {
            ModList list = ModList.get();
            if (list == null || !list.isLoaded(modId)) return false;
            var file = list.getModFileById(modId);
            if (file == null) return true;
            var manifest = file.getFile().getSecureJar().moduleDataProvider().getManifest();
            return manifest == null || manifest.getMainAttributes().getValue("LegacyConnector-Legacy-Version") == null;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }
}
