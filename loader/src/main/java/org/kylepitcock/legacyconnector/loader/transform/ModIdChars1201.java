package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Mod ids Forge 1.16 and older accepted but NeoForge 1.21.1 refuses ("Invalid modId ... does not match the standard: ^[a-z][a-z0-9_]{1,63}$"):
 * Forge 36 allowed {@code -} (and older loaders {@code .}) in an id. FML 4 keeps a mod's resource namespace apart from its id (mods.toml key
 * {@code namespace}), so such a mod loads under the valid id {@link #fmlId} ({@code -} and {@code .} become {@code _}) and keeps its original id as
 * its namespace: registry names, assets and data stay where they were. Every place FML compares ids follows: the {@code [[mods]]} id, dependency
 * tables of every jar (a dependent names the id too), {@code @Mod} and {@code @EventBusSubscriber(modid)}.
 */
public final class ModIdChars1201 {
    private static final Pattern VALID = Pattern.compile("^[a-z][a-z0-9_]{1,63}$");
    private static final Pattern MOD_ID_LINE = Pattern.compile("^(\\s*modId\\s*=\\s*)([\"'])([^\"']*)\\2(.*)$");
    private static final Pattern HEADER = Pattern.compile("^(\\s*\\[\\[?(?:dependencies|modproperties)\\.)([^\\]]+)(\\]\\]?.*)$");
    private static final String MOD = "Lnet/neoforged/fml/common/Mod;";
    private static final String SUBSCRIBER = "Lnet/neoforged/fml/common/EventBusSubscriber;";

    private ModIdChars1201() {}

    /** The id FML 4 accepts for {@code id}: unchanged when valid; else lower case with {@code -} and {@code .} as {@code _}. */
    public static String fmlId(String id) {
        if (id == null || VALID.matcher(id).matches()) return id;
        String fixed = id.toLowerCase(java.util.Locale.ROOT).replace('-', '_').replace('.', '_');
        return VALID.matcher(fixed).matches() ? fixed : id;
    }

    /**
     * The key path after {@code dependencies.} in a table header: only its first key is the mod id ({@code [dependencies.gtceu.mc-publish]} is a
     * table of the {@code gtceu} entry, not a mod {@code gtceu.mc-publish}); an id with a dot is quoted in TOML. The rest of the path stays as written.
     */
    static String headerKey(String path) {
        int end;
        if (path.startsWith("\"") || path.startsWith("'")) {
            end = path.indexOf(path.charAt(0), 1);
            if (end < 0) return path;
            String id = path.substring(1, end);
            String fixed = fmlId(id);
            // a fixed id needs no quotes (letters, digits and _ only)
            return (fixed.equals(id) ? path.substring(0, end + 1) : fixed) + path.substring(end + 1);
        }
        end = path.indexOf('.');
        String id = end < 0 ? path : path.substring(0, end);
        return fmlId(id) + (end < 0 ? "" : path.substring(end));
    }

    /** mods.toml with every invalid id made valid; a {@code [[mods]]} entry whose id changed keeps the original as its {@code namespace}. */
    static String rewriteToml(String toml) {
        if (toml == null) return null;
        StringBuilder out = new StringBuilder();
        boolean inMods = false;
        boolean hasNamespace = false;
        String pendingNamespace = null;
        String[] lines = toml.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String t = line.strip();
            if (t.startsWith("[")) {
                if (pendingNamespace != null && !hasNamespace) out.append("namespace=\"").append(pendingNamespace).append("\" # the mod's own id, kept as its namespace by Legacy Connector\n");
                pendingNamespace = null;
                hasNamespace = false;
                inMods = t.matches("\\[\\[mods]]\\s*(#.*)?");
                Matcher h = HEADER.matcher(line);
                if (h.matches()) line = h.group(1) + headerKey(h.group(2).strip()) + h.group(3);
            } else {
                if (inMods && t.matches("namespace\\s*=.*")) hasNamespace = true;
                Matcher m = MOD_ID_LINE.matcher(line);
                if (m.matches()) {
                    String id = m.group(3).strip();
                    String fixed = fmlId(id);
                    if (!fixed.equals(id)) {
                        line = m.group(1) + m.group(2) + fixed + m.group(2) + m.group(4);
                        if (inMods) pendingNamespace = id;
                    }
                }
            }
            out.append(line);
            if (i < lines.length - 1) out.append('\n');
        }
        if (pendingNamespace != null && !hasNamespace) {
            if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') out.append('\n');
            out.append("namespace=\"").append(pendingNamespace).append("\" # the mod's own id, kept as its namespace by Legacy Connector\n");
        }
        return out.toString();
    }

    /** Rewrites invalid ids in {@code @Mod} and {@code @EventBusSubscriber(modid)}; returns the number of annotations changed. */
    static int apply(List<ClassNode> nodes) {
        int changed = 0;
        for (ClassNode n : nodes) {
            if (n.visibleAnnotations == null) continue;
            for (AnnotationNode a : n.visibleAnnotations) {
                String key = a.desc.equals(MOD) ? "value" : a.desc.equals(SUBSCRIBER) ? "modid" : null;
                if (key == null || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (key.equals(a.values.get(i)) && a.values.get(i + 1) instanceof String id && !fmlId(id).equals(id)) {
                        a.values.set(i + 1, fmlId(id));
                        changed++;
                    }
                }
            }
        }
        return changed;
    }
}
