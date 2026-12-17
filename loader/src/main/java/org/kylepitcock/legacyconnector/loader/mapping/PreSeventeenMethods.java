package org.kylepitcock.legacyconnector.loader.mapping;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;

/**
 * The 1.7.10 SRG id of a Minecraft method that a 1.6.4, 1.5.2 or 1.4.7 list names by its own SRG id. Most methods kept their id across 1.7 ({@code
 * EntityPlayer.func_71065_l} is the same in 1.6.4 and 1.7.10), but MCP renumbered whole classes for 1.7 ({@code Block.harvestBlock} is {@code func_71893_a}
 * in 1.6.4 and {@code func_149636_a} in 1.7.10; most of {@code Block} and {@code Item}). A coremod site keyed by the old id would never meet the 1.7.10
 * place of the same method, so the key is joined by what stayed: the declaring class (through the forward class renames), the MCP name (through the forward
 * member renames, {@link ForwardMembers}) and the descriptor (class renames applied).
 *
 * <p>Tables: {@code legacy/<id>/notch.txt} of the old version and of 1.7.10 (which SRG id each class declares with which descriptor, in notch names, the
 * {@code C} lines give the MCP class names) and the MCP name tables of {@link McpMappings}. The join only rewrites an id when exactly one 1.7.10 method of
 * the class (or its 1.7.10 supertypes) has that name and descriptor; anything else stays as written, so a method without a counterpart is still reported as a
 * place without equivalent, never replayed at the wrong method.
 */
public final class PreSeventeenMethods {
    private static final Pattern REF = Pattern.compile(
            "(?:([A-Za-z0-9_/$]+)\\.)?(func_\\d+_[A-Za-z]+)(\\((?:\\[*(?:[ZBCSIJFD]|L[^;()]+;))*\\)\\[*(?:[ZBCSIJFDV]|L[^;()]+;))");
    private static final Pattern DESC_CLASS = Pattern.compile("L([^;()]+);");

    private static final Map<LegacyVersion, Table> OLD = new EnumMap<>(LegacyVersion.class);
    private static Table seventeen;

    private PreSeventeenMethods() {}

    /** Drops the loaded tables (perf.releaseLoaderData). */
    public static synchronized void releaseCaches() {
        OLD.clear();
        seventeen = null;
    }

    /**
     * {@code text} (a site key in the version's own class names) with every {@code [owner.]func_N(desc)} reference whose method was renumbered for 1.7 replaced
     * by the 1.7.10 id. Classes are left as written ({@code PreSeventeenKeys} renames them afterwards).
     */
    public static String toSeventeen(LegacyVersion v, String text) {
        if (v == null || v.forward() == null || text == null || !text.contains("func_")) return text;
        Matcher m = REF.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String id = join(v, m.group(1), m.group(2), m.group(3));
            String owner = m.group(1) == null ? "" : m.group(1) + ".";
            m.appendReplacement(out, Matcher.quoteReplacement(owner + id + m.group(3)));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** The 1.7.10 id of {@code owner.srg desc} (old names; owner may be null), or {@code srg} when it is unchanged or has no single counterpart. */
    public static synchronized String join(LegacyVersion v, String owner, String srg, String desc) {
        Table old = OLD.computeIfAbsent(v, k -> Table.load(k.id()));
        if (seventeen == null) seventeen = Table.load(LegacyVersion.V1_7_10.id());
        if (old.isEmpty() || seventeen.isEmpty()) return srg;
        List<String> owners = new ArrayList<>();
        if (owner != null) owners.add(owner);
        else for (String[] decl : old.declarations(srg)) if (decl[1].equals(desc)) owners.add(decl[0]);
        McpMappings oldNames = McpMappings.forVersion(v);
        McpMappings newNames = McpMappings.forVersion(LegacyVersion.V1_7_10);
        String mcp = oldNames.method(srg);
        ForwardMembers members = ForwardMembers.forVersion(v);
        String newDesc = mapDesc(v, desc);
        String found = null;
        for (String o : owners) {
            String newOwner = ForwardRenames.map(v, o);
            // the 1.7.10 class still declares the same id: nothing was renumbered
            if (seventeen.declares(newOwner, srg, newDesc)) return srg;
            String packaged = ForwardRenames.flat(v, o);
            String packagedDesc = flatDesc(v, desc);
            String renamed = members.method(packaged, srg, packagedDesc, null);
            if (renamed.equals(srg) && !mcp.equals(srg)) renamed = members.method(packaged, mcp, packagedDesc, null);
            if (renamed.equals(srg)) renamed = mcp;
            if (renamed.startsWith("func_")) continue; // no MCP name to join by
            String hit = seventeen.find(newOwner, renamed, newDesc, newNames);
            if (hit == null) continue;
            if (found != null && !found.equals(hit)) return srg; // two candidates: leave it
            found = hit;
        }
        return found != null ? found : srg;
    }

    /** The descriptor in the packaged (1.5.2/1.6.4) names the forward member tables use; unchanged but for 1.4.7's flat names. */
    private static String flatDesc(LegacyVersion v, String desc) {
        Matcher m = DESC_CLASS.matcher(desc);
        StringBuilder out = new StringBuilder();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement("L" + ForwardRenames.flat(v, m.group(1)) + ";"));
        m.appendTail(out);
        return out.toString();
    }

    private static String mapDesc(LegacyVersion v, String desc) {
        Matcher m = DESC_CLASS.matcher(desc);
        StringBuilder out = new StringBuilder();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement("L" + ForwardRenames.map(v, m.group(1)) + ";"));
        m.appendTail(out);
        return out.toString();
    }

    /** One version's {@code notch.txt}, in MCP class names. */
    private static final class Table {
        /** MCP class to its MCP supertypes. */
        private final Map<String, List<String>> supers = new HashMap<>();
        /** MCP class to {@code srg+desc} of what it declares. */
        private final Map<String, Map<String, String>> declared = new HashMap<>();
        /** SRG id to {@code [owner, desc]} of each declaration. */
        private final Map<String, List<String[]>> bySrg = new HashMap<>();

        boolean isEmpty() {
            return declared.isEmpty();
        }

        List<String[]> declarations(String srg) {
            return bySrg.getOrDefault(srg, List.of());
        }

        boolean declares(String owner, String srg, String desc) {
            for (String c = owner; c != null; ) {
                Map<String, String> d = declared.get(c);
                if (d != null && d.containsKey(srg + desc)) return true;
                List<String> up = supers.get(c);
                c = up == null || up.isEmpty() ? null : up.get(0);
            }
            return false;
        }

        /** The single SRG id that {@code owner} or a supertype declares with this MCP name and descriptor; null when none (or ambiguous in one class). */
        String find(String owner, String name, String desc, McpMappings names) {
            List<String> todo = new ArrayList<>(List.of(owner));
            for (int i = 0; i < todo.size() && i < 64; i++) {
                String c = todo.get(i);
                Map<String, String> d = declared.get(c);
                if (d != null) {
                    String hit = null;
                    for (Map.Entry<String, String> e : d.entrySet()) {
                        String key = e.getKey();
                        int paren = key.indexOf('(');
                        String srg = key.substring(0, paren);
                        if (!key.substring(paren).equals(desc) || !names.method(srg).equals(name)) continue;
                        if (hit != null && !hit.equals(srg)) return null;
                        hit = srg;
                    }
                    if (hit != null) return hit;
                }
                List<String> up = supers.get(c);
                if (up != null) for (String s : up) if (!todo.contains(s)) todo.add(s);
            }
            return null;
        }

        static Table load(String versionId) {
            Table t = new Table();
            String resource = "legacyconnector/legacy/" + versionId + "/notch.txt";
            Map<String, String> classes = new HashMap<>();
            List<String[]> rawSupers = new ArrayList<>();
            List<String[]> rawMethods = new ArrayList<>();
            try (InputStream in = PreSeventeenMethods.class.getClassLoader().getResourceAsStream(resource)) {
                if (in == null) return t;
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                    String[] p = line.split(" ");
                    if (p.length >= 3 && p[0].equals("C")) {
                        classes.put(p[1], p[2]);
                        rawSupers.add(p);
                    } else if (p.length >= 5 && p[0].equals("M") && p[4].startsWith("func_")) {
                        rawMethods.add(p);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Corrupt " + resource, e);
            }
            for (String[] p : rawSupers) {
                List<String> up = new ArrayList<>();
                if (p.length > 3 && !p[3].equals("-")) up.add(classes.getOrDefault(p[3], p[3]));
                if (p.length > 4 && !p[4].equals("-")) for (String i : p[4].split(",")) up.add(classes.getOrDefault(i, i));
                t.supers.put(p[2], up);
            }
            for (String[] p : rawMethods) {
                String owner = classes.getOrDefault(p[1], p[1]);
                Matcher m = DESC_CLASS.matcher(p[3]);
                StringBuilder desc = new StringBuilder();
                while (m.find()) m.appendReplacement(desc, Matcher.quoteReplacement("L" + classes.getOrDefault(m.group(1), m.group(1)) + ";"));
                m.appendTail(desc);
                t.declared.computeIfAbsent(owner, k -> new HashMap<>()).put(p[4] + desc, p[4]);
                t.bySrg.computeIfAbsent(p[4], k -> new ArrayList<>()).add(new String[] {owner, desc.toString()});
            }
            return t;
        }
    }
}
