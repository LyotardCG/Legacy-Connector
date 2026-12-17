package org.kylepitcock.legacyconnector.loader.transform.compat;

import java.util.Map;
import java.util.Set;
import org.kylepitcock.legacyconnector.loader.LibraryBridges;
import org.kylepitcock.legacyconnector.loader.transform.TranslationDeps;

/**
 * WTHIT (an API: block/entity tooltips) finds its plugins through {@code waila_plugins.json} / {@code wthit_plugins.json} in every mod file and runs their
 * initializers at load-complete. A translated 1.20.1 jar's plugin is written against the 1.20.1 WTHIT API (WTHIT 8, {@code IData$Serializer} and the
 * like), which the native 1.21.1 WTHIT does not have; the first such plugin stops the whole game in load-complete. With the native WTHIT installed, the
 * translated jars' plugin manifests are left out (those mods lose their WTHIT tooltips, nothing else).
 */
public final class WthitPlugins1201 {
    private static final Set<String> MANIFESTS = Set.of("waila_plugins.json", "wthit_plugins.json");

    private WthitPlugins1201() {}

    /** Removes the plugin manifests when the native WTHIT is installed; true when any went. */
    public static boolean dropManifests(Map<String, byte[]> resources) {
        if (MANIFESTS.stream().noneMatch(resources::containsKey)) return false;
        boolean nativeHost = LibraryBridges.installedModernIds().contains("wthit");
        if (TranslationDeps.active()) TranslationDeps.record("native-modid", "wthit", () -> String.valueOf(nativeHost));
        if (!nativeHost) return false;
        return resources.keySet().removeIf(MANIFESTS::contains);
    }
}
