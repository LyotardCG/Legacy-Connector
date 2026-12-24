package org.kylepitcock.legacyconnector.compat.optionalapi;

import java.nio.file.Files;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An optional library that is installed but whose API differs from the one a hosted older mod's integration code was written against (the 1.20.1
 * build of a library lacks a class the 1.16.5 build had) must not look present to that mod: the mod's own "library missing" path is the working one,
 * its integration classes would fail with {@code NoClassDefFoundError} at the first use (#659: Ripples of the Past and playerAnimator).
 * Each row names the mod id and a class of the old API; when the installed library's file lacks that class, {@code isLoaded(id)} answers false to the old mod.
 */
public final class OptionalApiProbe {
    private OptionalApiProbe() {}

    /** mod id of the library to the resource path of a class that its API the old mods use must contain. */
    private static final Map<String, String> PROBES = Map.of("playeranimator", "dev/kosmx/playerAnim/impl/IBendHelper.class");

    private static final Map<String, Boolean> ANSWERS = new ConcurrentHashMap<>();

    /** Whether the installed library {@code modId} still has the API the old mod is written against (true for an id without a row). */
    public static boolean compatible(net.neoforged.fml.ModList list, String modId) {
        String probe = modId == null ? null : PROBES.get(modId);
        if (probe == null || list == null) return true;
        return ANSWERS.computeIfAbsent(modId, id -> {
            try {
                var info = list.getModFileById(id);
                if (info == null) return true;
                return Files.exists(info.getFile().findResource(probe.split("/")));
            } catch (RuntimeException | LinkageError e) {
                return true;
            }
        });
    }
}
