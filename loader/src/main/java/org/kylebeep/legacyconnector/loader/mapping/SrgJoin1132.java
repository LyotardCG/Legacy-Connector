package org.kylebeep.legacyconnector.loader.mapping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Build step: the name tables of Minecraft 1.13.2 ({@code mc-classes.tsv}, {@code srg-mojang.tsv}). Mojang published no mappings before 1.14.4, so a 1.13.2 name
 * is found through 1.14.4: a member whose SRG id 1.14.4 kept takes that member's Mojang name, and a class is paired with the 1.14.4 class the evidence names. Strongest
 * first, one to one: a hand row, the ids of its members (a majority), the same MCP name, its place in the descriptors of methods both versions have, the same
 * enum constants, the 1.14 naming style of its name, the inner class of a pair; last, a class the ids place on an already paired one (1.14 merged the two).
 * {@code tools/compat/join_1132.py} is the same algorithm for the measuring tools; docs/wiki/Legacy-1.13.2-Estimate.md has the counts.
 *
 * <p>A class or id without a counterpart gets no row: it keeps its MCP name or id, and the tables of forward stage Y0 ({@code forward/1.13.2/}) are keyed by it.</p>
 */
public final class SrgJoin1132 {
    /** What a 1.13 class name's prefix became behind the name in 1.14. */
    private static final String[][] AFFIXES = {{"TileEntity", "TileEntity"}, {"Entity", "Entity"}, {"Item", "Item"}, {"Block", "Block"}, {"Model", "Model"},
            {"Render", "Renderer"}, {"Gui", "Screen"}, {"Gui", "Gui"}, {"Layer", "Layer"}, {"GenLayer", "Layer"}, {"Container", "Container"},
            {"Particle", "Particle"}, {"EntityAI", "Goal"}, {"NBTTag", "NBT"}};
    private static final Pattern CLASS_IN_DESC = Pattern.compile("L([^;]+);");
    private static final Pattern TYPE = Pattern.compile("\\[*(?:L[^;]+;|[BCDFIJSZV])");

    private SrgJoin1132() {}

    /** An MCPConfig {@code joined.tsrg} (tsrg1) in MCP class names. */
    static final class Tsrg {
        final Set<String> classes = new TreeSet<>();
        final Map<String, Set<String>> owners = new TreeMap<>();
        final Map<String, String> descriptors = new HashMap<>();
        final Map<String, Set<String>> constants = new HashMap<>();

        Tsrg(List<String> lines) {
            Map<String, String> names = new HashMap<>();
            for (String l : lines) if (!l.isBlank() && l.charAt(0) != '\t') names.put(l.split(" ")[0], l.split(" ")[1].strip());
            classes.addAll(names.values());
            String current = null;
            for (String l : lines) {
                if (l.isBlank()) continue;
                if (l.charAt(0) != '\t') {
                    current = names.get(l.split(" ")[0]);
                    continue;
                }
                String[] p = l.strip().split(" ");
                String name = p[p.length - 1];
                if (p.length == 2) {
                    if (name.startsWith("field_")) owners.computeIfAbsent(name, k -> new TreeSet<>()).add(current);
                    else if (!name.equals("$VALUES") && isConstant(name)) constants.computeIfAbsent(current, k -> new TreeSet<>()).add(name);
                } else if (name.startsWith("func_")) {
                    owners.computeIfAbsent(name, k -> new TreeSet<>()).add(current);
                    descriptors.putIfAbsent(name, CLASS_IN_DESC.matcher(p[1]).replaceAll(m -> Matcher.quoteReplacement("L" + names.getOrDefault(m.group(1), m.group(1)) + ";")));
                }
            }
        }

        private static boolean isConstant(String name) {
            return name.equals(name.toUpperCase(java.util.Locale.ROOT)) && !name.equals(name.toLowerCase(java.util.Locale.ROOT));
        }
    }

    private record Vote(int count, int total, String from, String to) {}

    /** MCP 1.13.2 class to MCP 1.14.4 class. */
    static Map<String, String> pairClasses(Tsrg a, Tsrg b, Map<String, String> hand) {
        Map<String, String> pairs = new TreeMap<>();
        Set<String> taken = new HashSet<>();
        hand.forEach((x, y) -> {
            if (!a.classes.contains(x) || !b.classes.contains(y)) return;
            pairs.put(x, y);                                  // two rows may name one class
            if (!a.classes.contains(y)) taken.add(y);         // else 1.13's class of that name keeps its own place
        });
        Map<String, Map<String, Integer>> byId = new TreeMap<>();
        a.owners.forEach((id, own) -> {
            Set<String> other = b.owners.get(id);
            if (own.size() == 1 && other != null && other.size() == 1) vote(byId, own.iterator().next(), other.iterator().next());
        });
        elect(byId, pairs, taken);
        for (String x : a.classes) if (b.classes.contains(x)) put(pairs, taken, x, x);
        Map<String, Map<String, Integer>> byPlace = new TreeMap<>();
        a.descriptors.forEach((id, d) -> {
            String e = b.descriptors.get(id);
            if (e == null) return;
            List<String> s = types(d), t = types(e);
            if (s.size() != t.size()) return;
            for (int i = 0; i < s.size(); i++) {
                String u = s.get(i), v = t.get(i);
                if (!u.endsWith(";") || !v.endsWith(";") || u.lastIndexOf('[') != v.lastIndexOf('[')) continue;
                String x = u.substring(u.indexOf('L') + 1, u.length() - 1), y = v.substring(v.indexOf('L') + 1, v.length() - 1);
                if (a.classes.contains(x) && b.classes.contains(y)) vote(byPlace, x, y);
            }
        });
        elect(byPlace, pairs, taken);
        Map<Set<String>, List<String>> enumsA = enums(a, pairs.keySet()), enumsB = enums(b, taken);
        enumsA.forEach((constants, xs) -> {
            List<String> ys = enumsB.getOrDefault(constants, List.of());
            if (xs.size() == 1 && ys.size() == 1) put(pairs, taken, xs.get(0), ys.get(0));
        });
        Map<String, List<String>> simple = new HashMap<>();
        for (String y : b.classes) if (!taken.contains(y)) simple.computeIfAbsent(y.substring(y.lastIndexOf('/') + 1), k -> new ArrayList<>()).add(y);
        for (String x : a.classes) {
            if (pairs.containsKey(x)) continue;
            Set<String> found = new TreeSet<>();
            for (String s : restyled(x.substring(x.lastIndexOf('/') + 1))) found.addAll(simple.getOrDefault(s, List.of()));
            if (found.size() == 1) put(pairs, taken, x, found.iterator().next());
        }
        List<String> inner = new ArrayList<>();
        for (String x : a.classes) if (x.indexOf('$') > 0 && !pairs.containsKey(x)) inner.add(x);
        inner.sort(Comparator.comparingLong((String x) -> x.chars().filter(c -> c == '$').count()).thenComparing(Comparator.naturalOrder()));
        for (String x : inner) {
            int dollar = x.lastIndexOf('$');
            String outer = pairs.get(x.substring(0, dollar)), name = x.substring(dollar + 1);
            if (outer != null && !name.chars().allMatch(Character::isDigit) && b.classes.contains(outer + "$" + name)) put(pairs, taken, x, outer + "$" + name);
        }
        for (String x : a.classes) {
            if (pairs.containsKey(x) || !byId.containsKey(x)) continue;
            int total = byId.get(x).values().stream().mapToInt(Integer::intValue).sum();
            byId.get(x).forEach((y, n) -> { if (n * 2 > total) pairs.put(x, y); });
        }
        return pairs;
    }

    private static void vote(Map<String, Map<String, Integer>> votes, String x, String y) {
        votes.computeIfAbsent(x, k -> new TreeMap<>()).merge(y, 1, Integer::sum);
    }

    /** Pairs every class with the one a majority of its votes names, the clearest elections first. */
    private static void elect(Map<String, Map<String, Integer>> votes, Map<String, String> pairs, Set<String> taken) {
        List<Vote> all = new ArrayList<>();
        votes.forEach((x, v) -> {
            int total = v.values().stream().mapToInt(Integer::intValue).sum();
            v.forEach((y, n) -> all.add(new Vote(n, total, x, y)));
        });
        all.sort(Comparator.comparingInt((Vote v) -> -v.count).thenComparing(Vote::from).thenComparing(Vote::to));
        for (Vote v : all) if (v.count * 2 > v.total) put(pairs, taken, v.from, v.to);
    }

    private static void put(Map<String, String> pairs, Set<String> taken, String x, String y) {
        if (pairs.containsKey(x) || taken.contains(y)) return;
        pairs.put(x, y);
        taken.add(y);
    }

    private static Map<Set<String>, List<String>> enums(Tsrg t, Set<String> done) {
        Map<Set<String>, List<String>> out = new HashMap<>();
        for (String c : t.classes) {
            Set<String> k = t.constants.get(c);
            if (k != null && k.size() >= 2 && !done.contains(c)) out.computeIfAbsent(k, x -> new ArrayList<>()).add(c);
        }
        return out;
    }

    static List<String> restyled(String simple) {
        int dollar = simple.indexOf('$');
        String head = dollar < 0 ? simple : simple.substring(0, dollar), tail = dollar < 0 ? "" : simple.substring(dollar);
        List<String> out = new ArrayList<>();
        for (String[] a : AFFIXES) if (head.startsWith(a[0]) && head.length() > a[0].length()) out.add(head.substring(a[0].length()) + a[1] + tail);
        if ((head.startsWith("SPacket") || head.startsWith("CPacket")) && head.length() > 7) out.add(head.charAt(0) + head.substring(7) + "Packet" + tail);
        return out;
    }

    private static List<String> types(String descriptor) {
        List<String> out = new ArrayList<>();
        Matcher m = TYPE.matcher(descriptor.substring(1).replace(")", ""));
        while (m.find()) out.add(m.group());
        return out;
    }

    /** The two tables; {@code mojangClasses} and {@code mojangMembers} are 1.14.4's (MCP class to Mojang class, SRG id to Mojang name). */
    record Tables(Map<String, String> classes, Map<String, String> members) {}

    static Tables join(Tsrg a, Tsrg b, Map<String, String> mojangClasses, Map<String, String> mojangMembers, Map<String, String> handClasses, Map<String, String> handMembers) {
        Map<String, String> pairs = pairClasses(a, b, handClasses);
        Map<String, String> classes = new TreeMap<>();
        pairs.forEach((x, y) -> {
            String m = mojangClasses.getOrDefault(y, y);
            if (!m.equals(x)) classes.put(x, m);
        });
        Map<String, String> members = new TreeMap<>();
        for (String id : a.owners.keySet()) {
            String name = mojangMembers.get(id);
            if (name == null && !b.owners.containsKey(id)) name = handMembers.get(id);
            if (name != null) members.put(id, name);
        }
        // an id that names two methods in 1.14.4 has a row per owner (SrgMojangTable.OWNER_KEY): the owners by their 1.13.2 names
        mojangMembers.forEach((key, name) -> {
            int at = key.indexOf(SrgMojangTable.OWNER_KEY);
            if (at < 0 || !a.owners.containsKey(key.substring(0, at))) return;
            String owner = key.substring(at + 1);
            pairs.forEach((x, y) -> { if (y.equals(owner)) members.put(key.substring(0, at + 1) + x, name); });
        });
        return new Tables(classes, members);
    }

    static Map<String, String> rows(List<String> lines) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String l : lines) {
            if (l.isBlank() || l.startsWith("#")) continue;
            String[] p = l.split("\t");
            if (p.length >= 2) out.put(p[0], p[1].strip());
        }
        return out;
    }

    /** {@code <1.13.2 joined.tsrg> <1.14.4 joined.tsrg> <1.14.4 mc-classes.tsv> <1.14.4 srg-mojang.tsv> <class-pairs-hand.tsv> <member-names-hand.tsv> <out dir>}. */
    public static void main(String[] args) throws IOException {
        if (args.length != 7) throw new IllegalArgumentException("Usage: SrgJoin1132 <1.13.2 tsrg> <1.14.4 tsrg> <1.14.4 classes> <1.14.4 members> <hand classes> <hand members> <out dir>");
        List<List<String>> in = new ArrayList<>();
        for (int i = 0; i < 6; i++) in.add(Files.readAllLines(Path.of(args[i]), StandardCharsets.UTF_8));
        Tsrg a = new Tsrg(in.get(0)), b = new Tsrg(in.get(1));
        Tables t = join(a, b, rows(in.get(2)), rows(in.get(3)), rows(in.get(4)), rows(in.get(5)));
        // a changed input that pairs next to nothing must fail the build, not ship a table that names nothing
        if (t.classes().size() < 3000 || t.members().size() < 20000) throw new IOException("1.13.2 name join too small: " + t.classes().size() + " classes, " + t.members().size() + " members");
        Path out = Path.of(args[6]);
        Files.createDirectories(out);
        write(out.resolve("mc-classes.tsv"), t.classes());
        write(out.resolve("srg-mojang.tsv"), t.members());
        System.out.println("1.13.2 names through 1.14.4: " + t.classes().size() + " of " + a.classes.size() + " classes, " + t.members().size() + " of " + a.owners.size() + " member ids");
    }

    private static void write(Path file, Map<String, String> rows) throws IOException {
        StringBuilder sb = new StringBuilder();
        rows.forEach((k, v) -> sb.append(k).append('\t').append(v).append('\n'));
        Files.writeString(file, sb, StandardCharsets.UTF_8);
    }
}
