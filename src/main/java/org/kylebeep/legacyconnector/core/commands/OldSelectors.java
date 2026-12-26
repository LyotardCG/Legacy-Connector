package org.kylebeep.legacyconnector.core.commands;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Target selectors as they were up to 1.12.2 ({@code @a[r=5,m=1,score_kills_min=2]}) in the words of the present ones. */
public final class OldSelectors {
    private static final Pattern SELECTOR = Pattern.compile("@([pares])\\[([^\\[\\]{}]*)\\]");
    /** Arguments only the old selectors have. */
    private static final Set<String> OLD = Set.of("r", "rm", "c", "m", "l", "lm", "rx", "rxm", "ry", "rym");

    private OldSelectors() {}

    /** The word with its selector in the present form; the word itself when it is none, or one that has nothing old in it. */
    public static String token(String word, UnaryOperator<String> entityType) {
        Matcher m = SELECTOR.matcher(word);
        if (!m.matches()) return word;
        Map<String, String> args = arguments(m.group(2));
        return isOld(m.group(1), m.group(2), args) ? modern(m.group(1), args, entityType) : word;
    }

    private static boolean isOld(String selector, String text, Map<String, String> args) {
        for (String part : text.split(",")) if (!part.isBlank() && part.indexOf('=') < 0) return true; // x, y, z, r by their place
        for (var e : args.entrySet()) {
            if (OLD.contains(e.getKey()) || e.getKey().startsWith("score_")) return true;
            if (e.getKey().equals("type") && (selector.equals("r") || !e.getValue().equals(e.getValue().toLowerCase(Locale.ROOT)))) return true;
        }
        return false;
    }

    public static Map<String, String> arguments(String args) {
        Map<String, String> out = new LinkedHashMap<>();
        if (args == null || args.isEmpty()) return out;
        String[] positional = {"x", "y", "z", "r"};
        int index = 0;
        for (String part : args.split(",")) {
            int eq = part.indexOf('=');
            if (eq < 0) {
                if (index < positional.length && !part.isEmpty()) out.put(positional[index], part);
                index++;
            } else {
                out.put(part.substring(0, eq), part.substring(eq + 1));
            }
        }
        return out;
    }

    /** The present selector for an old one's letter and arguments; {@code entityType} gives the present id of an old entity name. */
    public static String modern(String type, Map<String, String> args, UnaryOperator<String> entityType) {
        List<String> out = new ArrayList<>();
        range(out, "distance", args.get("rm"), args.get("r"));
        range(out, "level", args.get("lm"), args.get("l"));
        range(out, "x_rotation", args.get("rxm"), args.get("rx"));
        range(out, "y_rotation", args.get("rym"), args.get("ry"));
        for (String k : new String[] {"x", "y", "z", "dx", "dy", "dz", "name", "tag", "team"}) {
            if (args.containsKey(k)) out.add(k + "=" + args.get(k));
        }
        String mode = args.get("m");
        if (mode != null) {
            boolean not = mode.startsWith("!");
            String name = OldCommandLine.gameMode(not ? mode.substring(1) : mode);
            if (name != null) out.add("gamemode=" + (not ? "!" : "") + name);
        }
        String entity = args.get("type");
        if (entity != null) {
            boolean not = entity.startsWith("!");
            out.add("type=" + (not ? "!" : "") + entityType.apply(not ? entity.substring(1) : entity));
        }
        scores(out, args);
        String t = type;
        String c = args.get("c");
        if (c != null) {
            try {
                int count = Integer.parseInt(c);
                if (count != 0) {
                    out.add("limit=" + Math.abs(count));
                    if (!"r".equals(type)) out.add("sort=" + (count < 0 ? "furthest" : "nearest"));
                }
            } catch (NumberFormatException e) {
                // ignored, as 1.12 did
            }
        }
        if ("r".equals(type) && entity != null) {
            // 1.12's @r with a type picks any entity of that type; modern @r is players only
            t = "e";
            out.add("sort=random");
            if (c == null) out.add("limit=1");
        }
        return "@" + t + (out.isEmpty() ? "" : "[" + String.join(",", out) + "]");
    }

    private static void range(List<String> out, String name, String min, String max) {
        if (min != null || max != null) out.add(name + "=" + (min == null ? "" : min) + ".." + (max == null ? "" : max));
    }

    /** {@code score_<objective>} is the most, {@code score_<objective>_min} the least. */
    private static void scores(List<String> out, Map<String, String> args) {
        Map<String, String[]> found = new LinkedHashMap<>();
        for (var e : args.entrySet()) {
            if (!e.getKey().startsWith("score_")) continue;
            boolean min = e.getKey().endsWith("_min");
            String objective = e.getKey().substring("score_".length(), e.getKey().length() - (min ? "_min".length() : 0));
            found.computeIfAbsent(objective, k -> new String[] {"", ""})[min ? 0 : 1] = e.getValue();
        }
        if (found.isEmpty()) return;
        List<String> all = new ArrayList<>();
        for (var e : found.entrySet()) all.add(e.getKey() + "=" + e.getValue()[0] + ".." + e.getValue()[1]);
        out.add("scores={" + String.join(",", all) + "}");
    }
}
