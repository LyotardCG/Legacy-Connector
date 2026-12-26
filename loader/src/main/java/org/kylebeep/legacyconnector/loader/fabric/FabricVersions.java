package org.kylebeep.legacyconnector.loader.fabric;

import com.google.gson.JsonElement;

/** The version predicates of fabric.mod.json ({@code ~1.20}, {@code >=1.20.1 <1.21}, {@code 1.20.x}, a list = any of them), as Fabric Loader reads them. */
final class FabricVersions {
    private FabricVersions() {}

    /** Whether a {@code depends} value (one predicate, or a list of alternatives) admits {@code version}. */
    static boolean admits(JsonElement range, String version) {
        if (range == null || range.isJsonNull()) return false;
        if (range.isJsonArray()) {
            for (JsonElement e : range.getAsJsonArray()) if (admits(e, version)) return true;
            return false;
        }
        return range.isJsonPrimitive() && admits(range.getAsString(), version);
    }

    static boolean admits(String predicate, String version) {
        for (String term : predicate.strip().split("\\s+")) if (!term.isEmpty() && !term(term, version)) return false;
        return true;
    }

    private static boolean term(String term, String version) {
        if (term.equals("*")) return true;
        String op = "";
        for (String o : new String[] {">=", "<=", ">", "<", "=", "~", "^"}) {
            if (term.startsWith(o)) {
                op = o;
                break;
            }
        }
        String wanted = term.substring(op.length());
        String[] core = core(wanted).split("\\.");
        for (int i = 0; i < core.length; i++) {
            if (!core[i].equals("x") && !core[i].equals("X") && !core[i].equals("*")) continue;
            String[] have = core(version).split("\\.");
            for (int k = 0; k < i; k++) if (number(have, k) != number(core, k)) return false;
            return true;
        }
        int c = compare(version, wanted);
        return switch (op) {
            case ">=" -> c >= 0;
            case "<=" -> c <= 0;
            case ">" -> c > 0;
            case "<" -> c < 0;
            case "~" -> c >= 0 && same(version, wanted, 2);
            case "^" -> c >= 0 && same(version, wanted, 1);
            default -> c == 0;
        };
    }

    private static boolean same(String a, String b, int parts) {
        String[] x = core(a).split("\\."), y = core(b).split("\\.");
        for (int i = 0; i < parts; i++) if (number(x, i) != number(y, i)) return false;
        return true;
    }

    /** Semantic version order: numbers, then a pre-release ({@code 1.21-}, {@code 1.21-alpha.1}) below its release; build metadata does not count. */
    static int compare(String a, String b) {
        String[] x = core(a).split("\\."), y = core(b).split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int c = Integer.compare(number(x, i), number(y, i));
            if (c != 0) return c;
        }
        String p = pre(a), q = pre(b);
        if (p == null || q == null) return p == q ? 0 : p == null ? 1 : -1;
        return p.compareTo(q);
    }

    private static String core(String v) {
        v = v.split("\\+", 2)[0];
        int dash = v.indexOf('-');
        return dash < 0 ? v : v.substring(0, dash);
    }

    private static String pre(String v) {
        v = v.split("\\+", 2)[0];
        int dash = v.indexOf('-');
        return dash < 0 ? null : v.substring(dash + 1);
    }

    private static int number(String[] parts, int i) {
        if (i >= parts.length) return 0;
        try {
            return Integer.parseInt(parts[i]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
