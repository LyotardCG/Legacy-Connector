package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Mods that load with their copies of Minecraft 1.21.1 content switched off ({@code backport-copies.tsv}): they bring content of their own beside it, so
 * leaving them out ({@link BackportMods}) would lose that. The loader decides which mods it applies to, by id and compared mod version, and tells the runtime
 * ({@link LoaderFlags#BACKPORT_COPIES}), which answers the mod's switches and translates what a world holds of the copies.
 */
public final class BackportCopies {
    /** {@code true} (default) switches the copies off, {@code false} keeps them, a comma separated list of the mod's own switches keeps those. */
    public static final String KEY = "mods.disableBackportCopies";
    private static final String CONFIG = "config/legacyconnector.properties";

    record Row(String id, Set<String> versions, Set<String> checked, String content) {}

    private static final Map<String, Row> ROWS = load();
    private static volatile boolean disable; // Forge 1.20.1 port: the tables compare with 1.21.1, so the copies stay on and the mods of BackportMods load
    private static volatile Set<String> keep = Set.of();

    private BackportCopies() {}

    private static Map<String, Row> load() {
        Map<String, Row> out = new LinkedHashMap<>();
        try (java.io.InputStream in = BackportCopies.class.getResourceAsStream("/legacyconnector/backport-copies.tsv")) {
            if (in == null) throw new IllegalStateException("backport-copies.tsv is missing from the loader");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] c = line.split("\t", -1);
                if (c.length != 4) throw new IllegalStateException("backport-copies.tsv: " + line);
                String id = c[0].trim().toLowerCase(Locale.ROOT);
                out.put(id, new Row(id, Set.of(c[1].trim().split(",")), Set.of(c[2].trim().toLowerCase(Locale.ROOT).split(",")), c[3].trim()));
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return Collections.unmodifiableMap(out);
    }

    static Map<String, Row> table() {
        return ROWS;
    }

    /** Reads {@link #KEY} (called when the config is read at startup). */
    static void configure(Properties config) {
        String prop = LoaderFlags.DISABLE_BACKPORT_COPIES.get();
        String value = (prop != null && !prop.isBlank() ? prop : config.getProperty(KEY, "false")).trim();
        disable = !value.equalsIgnoreCase("false");
        Set<String> kept = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (disable && !value.equalsIgnoreCase("true")) for (String s : value.split(",")) if (!s.isBlank()) kept.add(s.trim());
        keep = Collections.unmodifiableSet(kept);
    }

    private static Row row(LegacyModDecl mod, LegacyJar jar) {
        Row r = mod.legacyId == null ? null : ROWS.get(mod.legacyId.toLowerCase(Locale.ROOT));
        LegacyVersion mc = jar.sourceVersion != null ? jar.sourceVersion : jar.version;
        return r != null && mc != null && r.versions().contains(mc.id()) ? r : null;
    }

    /**
     * Notes in the report for every listed mod among the jars that load, and the value the runtime reads: {@code id}, or {@code id:kept,switches}, one per mod,
     * separated by {@code ;}. Empty when no mod is concerned or the pack keeps the copies.
     */
    static String apply(List<LegacyJar> loading, java.util.function.BiConsumer<LegacyJar, String> note) {
        StringBuilder out = new StringBuilder();
        for (LegacyJar jar : loading) {
            for (LegacyModDecl mod : jar.mods) {
                Row r = row(mod, jar);
                if (r == null || !disable) continue;
                String version = BackportMods.version(mod, jar);
                if (version == null || !r.checked().contains(version.toLowerCase(Locale.ROOT))) {
                    note.accept(jar, "brings copies of Minecraft 1.21.1 content (" + r.content() + "); its version " + version + " has not been compared with Minecraft"
                            + " 1.21.1, so they stay on and may double the game's");
                    continue;
                }
                note.accept(jar, "its copies of Minecraft 1.21.1 content (" + r.content() + ") are off, the game's own are used, and the ones saved in a world become"
                        + " the game's for good" + (keep.isEmpty() ? "" : " (kept on: " + String.join(", ", keep) + ")") + "; " + KEY + " = false in " + CONFIG + " keeps them");
                if (out.length() > 0) out.append(';');
                out.append(r.id());
                if (!keep.isEmpty()) out.append(':').append(String.join(",", keep));
            }
        }
        return out.toString();
    }
}
