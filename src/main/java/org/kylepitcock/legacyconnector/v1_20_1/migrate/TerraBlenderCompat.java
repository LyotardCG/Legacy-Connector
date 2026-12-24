package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import terrablender.config.Config;

/**
 * TerraBlender's config API, 1.20.1 (3.0.x) to 1.21.1 (4.x). TerraBlender is a library the pack runs as its NeoForge 1.21.1 build
 * ({@code libraries.tsv}), so a 1.20.1 mod's calls into it are translated here (rows in {@code lib-calls.tsv}).
 * <p>
 * 1.20.1's {@code Config.add(comment, key, default)} and {@code addNumber(comment, key, default, min, max)} took the comment first and a key relative to
 * the section the config had pushed ({@code push("general")}); 1.21.1's {@code add(path, default, comment)} and {@code addNumber(path, default, min, max,
 * comment)} take the full dotted path and the comment last. A mixin that redirects TerraBlender's own {@code addNumber} calls (a {@code W} row of
 * {@code mixin-targets.tsv}) gets the old operands: the leaf key ({@link #sectionKey}, which remembers the section), and its own call of the old
 * method goes back under that section here.
 */
public final class TerraBlenderCompat {
    private TerraBlenderCompat() {}

    /** The section of the last path a redirect handler was given as a 1.20.1 key: the handler's own call of the old method belongs to it. */
    private static final ThreadLocal<String> SECTION = new ThreadLocal<>();

    /** A 1.21.1 config path as the 1.20.1 key ({@code general.vanilla_overworld_region_weight} -> {@code vanilla_overworld_region_weight}). */
    public static String sectionKey(String path) {
        if (path == null) return null;
        int dot = path.lastIndexOf('.');
        SECTION.set(dot < 0 ? null : path.substring(0, dot + 1));
        return dot < 0 ? path : path.substring(dot + 1);
    }

    /** The 1.21.1 path of a 1.20.1 key: a key a redirect handler was given goes back under its section; a dotted or unknown key stays as it is. */
    static String path(String key) {
        String section = SECTION.get();
        SECTION.remove();
        return section == null || key == null || key.indexOf('.') >= 0 ? key : section + key;
    }

    /** 1.20.1's {@code Config.addNumber(comment, key, default, min, max)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Number addNumber(Config config, String comment, String key, Number defaultValue, Number min, Number max) {
        return (Number) config.addNumber(path(key), (Number & Comparable) defaultValue, (Number & Comparable) min, (Number & Comparable) max, comment);
    }

    /** 1.20.1's {@code Config.add(comment, key, default)}. */
    public static Object add(Config config, String comment, String key, Object defaultValue) {
        return config.add(path(key), defaultValue, comment);
    }
}
