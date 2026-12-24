package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyModDecl;

/**
 * Honest report for coremods of a source version hosted as 1.12.2 (1.8.9 to 1.11.2). Such a coremod patches Minecraft's own classes by
 * the names of its Minecraft version (Render Player API 1.9.4 renames and wraps RenderPlayer's methods); the layer shows it no class of that version, so the
 * only part that takes effect is what it ADDS to game classes (generated mixins on the shim). Its hooks into the game's code are not replayed, and a mod that
 * needs the coremod for its effect (a mod requiring Render Player API) then loads without it taking effect. Decision for issue 704: report it, do not pretend.
 */
public final class SourceCoremodNotes {
    private SourceCoremodNotes() {}

    static boolean sourceCoremod(LegacyJar jar) {
        return jar.coreModClass != null && !jar.coreModClass.isBlank() && jar.sourceVersion != null && jar.sourceVersion.isSourceOn1122();
    }

    private static List<String> ids(LegacyJar jar) {
        List<String> ids = new ArrayList<>(jar.containerModIds);
        if (jar.containerMod != null && jar.containerMod.legacyId != null) ids.add(jar.containerMod.legacyId);
        for (LegacyModDecl m : jar.mods) if (m.legacyId != null) ids.add(m.legacyId);
        return ids;
    }

    /** True when the FML dependency string names {@code id}. */
    static boolean depends(String dependencies, String id) {
        return dependencies != null && Pattern.compile("(?:^|;)\\s*(?:required-after|required-before|after|before):" + Pattern.quote(id) + "(?:@|;|$)").matcher(dependencies).find();
    }

    /** Adds the report notes and returns the log lines (one per coremod jar). */
    public static List<String> apply(List<LegacyJar> jars) {
        List<String> log = new ArrayList<>();
        Map<LegacyJar, List<String>> needing = new LinkedHashMap<>();
        for (LegacyJar core : jars) {
            if (!sourceCoremod(core)) continue;
            String version = core.sourceVersion.id();
            core.notes.add("Coremod of Minecraft " + version + ": what it adds to game classes works, but its patches of the game's own code (hooks, replaced methods) are not applied for " + version + " mods; its effect is missing");
            List<String> ids = ids(core);
            for (LegacyJar other : jars) {
                if (other == core) continue;
                for (LegacyModDecl m : other.mods) {
                    for (String id : ids) {
                        if (depends(m.dependencies, id)) {
                            needing.computeIfAbsent(other, k -> new ArrayList<>()).add(core.fileName());
                            other.notes.add(core.fileName() + " is required here, but a coremod of Minecraft " + version + " does not change the game's own code: what this mod does through it (for Render Player API: its player model and layers) will not work");
                        }
                    }
                }
            }
            log.add(core.fileName() + " is a Minecraft " + version + " coremod: its changes to the game's own code are not applied (only members it adds to game classes), so it has no effect"
                    + (needing.isEmpty() ? "" : "; mods needing it: " + needing.keySet().stream().map(LegacyJar::fileName).distinct().toList()));
        }
        return log;
    }
}
