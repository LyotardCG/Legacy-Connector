package org.kylepitcock.legacyconnector.loader.transform.compat;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyModDecl;
import org.kylepitcock.legacyconnector.loader.NativeLibraries1201;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;

/**
 * {@link PalladiumKubeJS1201} migrates Palladium's KubeJS integration (plugin, builders, events, addon scripts) to KubeJS 7, the NeoForge 1.21.1 build.
 * Next to a hosted (translated) KubeJS 2001 / Rhino 2001 that plugin cannot load ("NoClassDefFoundError: dev/latvian/mods/kubejs/plugin/KubeJSPlugin"),
 * so none of the abilities, conditions and items the addon packs register through KubeJS scripts exist (Alien Evolution: "Ability ... does not exist").
 * With Palladium in the pack the hosted KubeJS 2001 and Rhino 2001 are therefore not loaded and the report says to install the native builds.
 */
public final class PalladiumKubeJSHost1201 {
    private static final Set<String> HOSTED_KUBEJS_IDS = Set.of("kubejs", "rhino");
    private static final String PALLADIUM_ID = "palladium";
    public static final String INSTALL_HINT = "Install the NeoForge 1.21.1 builds of KubeJS (https://modrinth.com/mod/kubejs) and Rhino (https://modrinth.com/mod/rhino)";

    private PalladiumKubeJSHost1201() {}

    /** The hosted KubeJS 2001 / Rhino 2001 jars to leave out (with the reason) and nothing when Palladium is absent or a native KubeJS is installed. */
    public static Map<LegacyJar, NativeLibraries1201.RefusedDep> refusedHostedJars(List<LegacyJar> jars, Set<String> installedModernIds) {
        Map<LegacyJar, NativeLibraries1201.RefusedDep> out = new IdentityHashMap<>();
        if (installedModernIds.contains("kubejs")) return out;
        boolean palladium = false;
        for (LegacyJar j : jars) {
            if (j.version != LegacyVersion.V1_20_1) continue;
            for (LegacyModDecl m : j.mods) palladium |= PALLADIUM_ID.equals(m.legacyId.toLowerCase(Locale.ROOT));
        }
        if (!palladium) return out;
        for (LegacyJar j : jars) {
            if (j.version != LegacyVersion.V1_20_1 || j.mods.isEmpty()) continue;
            boolean all = true;
            for (LegacyModDecl m : j.mods) all &= HOSTED_KUBEJS_IDS.contains(m.legacyId.toLowerCase(Locale.ROOT));
            if (all) {
                out.put(j, new NativeLibraries1201.RefusedDep("Palladium", "kubejs", "not loaded: Palladium's KubeJS support is written for the NeoForge 1.21.1 builds of KubeJS and Rhino, not for this 1.20.1 copy; install https://modrinth.com/mod/kubejs and https://modrinth.com/mod/rhino", INSTALL_HINT));
            }
        }
        return out;
    }
}
