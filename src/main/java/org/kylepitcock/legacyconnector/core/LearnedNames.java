package org.kylepitcock.legacyconnector.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The names legacy subtypes were registered under, kept across starts so an id never changes back to a number (or to another name) on a
 * start where the mod cannot name the subtype. Also holds names of subtypes that their mod could only give once it had fully loaded. A subtype is registered while its mod is still loading,
 * and some mods build a subtype's name from state that is filled later (their own item tables, the entity list, a language file their
 * own loader reads): it then has no name yet and is registered as {@code <base>_<number>}. Once every mod has loaded (and again when the
 * game's languages are loaded) the layer asks the numbered subtypes for their names, keeps them in
 * {@code config/legacyconnector/learned-names.txt} and registers each one under its name from the next start on. The numbered id stays an
 * alias, so worlds saved meanwhile keep their items. The file is kept (never rewritten without its entries), since a world saved with a
 * learned name needs it to resolve that name.
 */
public final class LearnedNames {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Names");
    /** namespace TAB derived numbered path -> learned path. */
    private static Map<String, String> names;
    private static boolean changed;

    private LearnedNames() {
    }

    private static Path file() {
        return net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("legacyconnector").resolve("learned-names.txt");
    }

    /** Off outside a game (unit tests): no config folder, so nothing is kept between calls either. */
    private static boolean off;

    private static synchronized Map<String, String> names() {
        if (names != null) return names;
        names = new TreeMap<>();
        Path f;
        try {
            f = file();
            if (f == null) throw new IllegalStateException("no config folder");
        } catch (RuntimeException | LinkageError e) {
            off = true;
            return names;
        }
        try {
            if (Files.isRegularFile(f)) {
                for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] c = line.split("\t");
                    if (c.length >= 3 && NameMappings.ownPath(c[2]) != null) names.put(c[0] + "\t" + c[1], c[2]);
                }
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not read the learned subtype names", e);
        }
        return names;
    }

    /** The learned name of a numbered subtype (its derived id), or null. */
    public static String get(String namespace, String derivedPath) {
        Map<String, String> n = names();
        return off ? null : n.get(namespace + "\t" + derivedPath);
    }

    /** Whether a learned name is in use by any entry (two subtypes never learn the same name). */
    public static synchronized boolean used(String namespace, String path) {
        for (var e : names().entrySet()) if (e.getValue().equals(path) && e.getKey().startsWith(namespace + "\t")) return true;
        return false;
    }

    /** Records the name a numbered subtype shows now; true when it is new. */
    public static synchronized boolean learn(String namespace, String derivedPath, String name) {
        String key = namespace + "\t" + derivedPath;
        if (names().containsKey(key) || off) return false;
        names().put(key, name);
        changed = true;
        return true;
    }

    /** Writes the file when anything was learned. */
    public static synchronized void save() {
        if (!changed || off) return;
        changed = false;
        StringBuilder sb = new StringBuilder();
        sb.append("# Legacy Connector: the names of legacy subtypes, kept so their ids stay the same across starts (docs/wiki/Bridges.md, \"Subtype ids\").\n")
                .append("# namespace<TAB>numbered id<TAB>name. Used from the next start on; the numbered id stays an alias. Keep this file: a world saved\n")
                .append("# with a learned name needs it. Delete a line to give that subtype its number back.\n");
        names().forEach((k, v) -> sb.append(k).append('\t').append(v).append('\n'));
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Could not write {}", file(), e);
        }
    }
}
