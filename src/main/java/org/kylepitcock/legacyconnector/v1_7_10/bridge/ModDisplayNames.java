package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code Loader.isModLoaded} by display name. FML 1.7.10 (and the older versions hosted on its shim) looked mods up by mod id only, so an
 * integration that asked for a mod's display name ("Some Mod" for the id "SomeMod") never ran, not even in the original game. The layer
 * deliberately differs from FML here: when no mod id matches, a name that exactly one loaded mod carries as its display name (mcmod.info
 * {@code name}, case-sensitive) stands for that mod's id. An ambiguous name stays unknown. Each such lookup is logged once, so reports show it.
 */
public final class ModDisplayNames {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Loader");
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    private ModDisplayNames() {}

    /** Marks a display name several mods share in an {@link #index}. */
    private static final String AMBIGUOUS = "";

    /** Display name -> the one mod id carrying it ({@code idToName}: mod id -> display name); names several mods share map to a marker. */
    public static Map<String, String> index(Map<String, String> idToName) {
        Map<String, String> out = new HashMap<>();
        for (var e : idToName.entrySet()) {
            if (e.getValue() == null || e.getValue().isEmpty()) continue;
            out.merge(e.getValue(), e.getKey(), (a, b) -> a.equals(b) ? a : AMBIGUOUS);
        }
        return out;
    }

    /**
     * The mod id {@code name} stands for: a mod id equal to it (ignoring case) wins ({@code ids}, lower case); else the id of the one mod whose
     * display name equals it exactly ({@code byName}, from {@link #index}); else null (no such name, or several mods share it).
     */
    public static String resolve(String name, Set<String> ids, Map<String, String> byName) {
        if (name == null || name.isEmpty()) return null;
        if (ids.contains(name.toLowerCase(Locale.ROOT))) return name;
        String id = byName.get(name);
        return id == null || id.equals(AMBIGUOUS) ? null : id;
    }

    /** Logs once per name that {@code caller} found mod {@code id} by its display name. */
    public static void logMatch(String caller, String name, String id) {
        if (LOGGED.add(name)) LOG.info("{} checks for mod '{}' by display name; matched mod id '{}'", caller == null ? "A mod" : caller, name, id);
    }
}
