package org.kylebeep.legacyconnector.loader.fabric;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipFile;

/**
 * Intermediary names (the names every published Fabric mod is compiled against) to Mojang names of one Minecraft version.
 * <p>
 * {@link #main} joins FabricMC's intermediary table (CC0, tiny v1 or v2: official -> intermediary) with Mojang's {@code client.txt} (Mojang -> official) at
 * build time; the result is packed into the loader and never committed, like the SRG tables. A member's intermediary id ({@code method_1234},
 * {@code field_1234}, {@code comp_1234}) names one member of the whole game, so the table needs no owner; the ten ids 1.20.1 gave to two members are told
 * apart by their descriptor ({@link #described}).
 */
public final class FabricNameTable {
    /** Internal class names, intermediary to Mojang; inner classes with their full name. */
    public final Map<String, String> classes = new HashMap<>();
    /** {@code method_}, {@code field_} and {@code comp_} ids to Mojang names. */
    public final Map<String, String> members = new HashMap<>();
    /** The ids of {@link #members} that stand for two members: {@code id + descriptor} (intermediary class names) to the Mojang name. */
    public final Map<String, String> described = new HashMap<>();

    private static final Map<String, FabricNameTable> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    public static String resource(String version) {
        return "legacyconnector/mappings/fabric-" + version + "/intermediary-mojang.tsv";
    }

    /** The packed table of a Minecraft version; empty ({@link #available}) when this build has none. */
    public static FabricNameTable get(String version) {
        return CACHE.computeIfAbsent(version, v -> {
            FabricNameTable t = new FabricNameTable();
            try (InputStream in = FabricNameTable.class.getClassLoader().getResourceAsStream(resource(v))) {
                if (in != null) t.read(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
            } catch (IOException e) {
                throw new IllegalStateException("Corrupt table " + resource(v), e);
            }
            return t;
        });
    }

    public boolean available() {
        return !classes.isEmpty();
    }

    void read(BufferedReader in) throws IOException {
        for (String l; (l = in.readLine()) != null; ) {
            if (l.isEmpty() || l.charAt(0) == '#') continue;
            String[] a = l.split("\t");
            (a[0].equals("c") ? classes : a[0].equals("d") ? described : members).put(a[1], a[2]);
        }
    }

    /**
     * The names of the installed game, from the table Sinytra Connector's jar carries (tiny, with an intermediary and a mojang column); empty when it has none.
     */
    static FabricNameTable installed(Path connector) {
        FabricNameTable t = new FabricNameTable();
        if (connector == null) return t;
        try (ZipFile zip = new ZipFile(connector.toFile())) {
            var entry = zip.getEntry("mappings/mappings.tiny");
            if (entry == null) return t;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8))) {
                t.readTiny(in.lines().toList());
            }
        } catch (IOException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger(FabricNameTable.class).warn("Legacy Connector: no names of Fabric mods for this Minecraft version in {}: {}", connector.getFileName(), e.toString());
            return new FabricNameTable();
        }
        return t;
    }

    void readTiny(List<String> lines) {
        if (lines.isEmpty()) return;
        String[] head = lines.get(0).split("\t");
        boolean v1 = head[0].equals("v1");
        List<String> spaces = List.of(head).subList(v1 ? 1 : Math.min(3, head.length), head.length);
        int from = spaces.indexOf("intermediary"), to = spaces.indexOf("mojang");
        if (from < 0 || to < 0) return;
        Map<String, String> first = new HashMap<>(); // the names descriptors are written in, to intermediary
        for (String l : lines) {
            String[] a = l.split("\t");
            if (!a[0].equals(v1 ? "CLASS" : "c") || a.length <= 1 + Math.max(from, to)) continue;
            first.put(a[1], a[1 + from]);
            if (!a[1 + from].equals(a[1 + to])) classes.put(a[1 + from], a[1 + to]);
        }
        Map<String, Map<String, String>> byId = new HashMap<>(); // id to its names, by descriptor
        for (String l : lines.subList(1, lines.size())) {
            String[] a = l.split("\t");
            boolean member = v1 ? a[0].equals("METHOD") || a[0].equals("FIELD") : a.length > 3 && a[0].isEmpty() && (a[1].equals("m") || a[1].equals("f"));
            if (!member || a.length <= 3 + Math.max(from, to)) continue;
            String id = a[3 + from], name = a[3 + to];
            if (id.equals(name) || id.isEmpty() || name.isEmpty()) continue;
            members.putIfAbsent(id, name);
            byId.computeIfAbsent(id, k -> new TreeMap<>()).put(a[2], name);
        }
        byId.forEach((id, names) -> {
            if (new java.util.HashSet<>(names.values()).size() < 2) return;
            names.forEach((desc, name) -> described.put(id + CLASS_IN_DESC.matcher(desc)
                    .replaceAll(m -> java.util.regex.Matcher.quoteReplacement("L" + first.getOrDefault(m.group(1), m.group(1)) + ";")), name));
        });
    }

    /** {@code FabricNameTable <intermediary tiny, or a jar holding mappings/mappings.tiny> <client.txt> <output.tsv>}. */
    public static void main(String[] args) throws IOException {
        List<String> tiny;
        Path source = Path.of(args[0]);
        if (args[0].endsWith(".jar")) {
            try (ZipFile zip = new ZipFile(source.toFile()); InputStream in = zip.getInputStream(zip.getEntry("mappings/mappings.tiny"))) {
                tiny = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            }
        } else tiny = Files.readAllLines(source);
        List<String> report = new ArrayList<>();
        Map<String, String> rows = join(tiny, Files.readAllLines(Path.of(args[1])), report);
        if (rows.size() < 10_000) throw new IllegalStateException("Only " + rows.size() + " intermediary names from " + source + ": " + report);
        StringBuilder out = new StringBuilder("# generated at build time: intermediary to Mojang names\n");
        rows.forEach((k, v) -> out.append(k).append('\t').append(v).append('\n'));
        Path target = Path.of(args[2]);
        Files.createDirectories(target.toAbsolutePath().getParent());
        Files.writeString(target, out);
        report.forEach(System.out::println);
    }

    /** The Mojang name of a member id; {@code descriptor} may be null. Null when the table does not know the id. */
    String member(String id, String descriptor) {
        String r = descriptor == null || described.isEmpty() ? null : described.get(id + descriptor);
        return r != null ? r : members.get(id);
    }

    /** The rows of a tiny file in the shape of tiny v2: v1, which FabricMC's jar without a classifier holds, names the owner in every member row. */
    private static List<String> v2(List<String> tiny) {
        if (tiny.isEmpty() || !tiny.get(0).startsWith("v1\t")) return tiny;
        Map<String, List<String>> byOwner = new java.util.LinkedHashMap<>();
        for (String l : tiny) {
            String[] a = l.split("\t");
            if (a[0].equals("CLASS")) byOwner.computeIfAbsent(a[1], k -> new ArrayList<>()).add(0, "c\t" + a[1] + "\t" + a[2]);
            else if (a[0].equals("FIELD") || a[0].equals("METHOD")) {
                byOwner.computeIfAbsent(a[1], k -> new ArrayList<>()).add("\t" + (a[0].equals("FIELD") ? "f" : "m") + "\t" + a[2] + "\t" + a[3] + "\t" + a[4]);
            }
        }
        List<String> out = new ArrayList<>(tiny.size());
        byOwner.forEach((owner, rows) -> {
            if (!rows.get(0).startsWith("c\t")) out.add("c\t" + owner + "\t" + owner); // a class with its real name has no row of its own
            out.addAll(rows);
        });
        return out;
    }

    /** Rows {@code c<TAB>class -> name}, {@code m<TAB>id -> name} and, for an id with two names, {@code d<TAB>id+descriptor -> name}. */
    static Map<String, String> join(List<String> tinyFile, List<String> mojang, List<String> report) {
        List<String> tiny = v2(tinyFile);
        Map<String, String> classToObf = new HashMap<>(), obfToClass = new HashMap<>();
        for (String l : mojang) {
            if (l.isEmpty() || l.charAt(0) == '#' || l.charAt(0) == ' ') continue;
            int at = l.indexOf(" -> ");
            String named = l.substring(0, at).replace('.', '/');
            String obf = l.substring(at + 4, l.length() - 1).replace('.', '/');
            classToObf.put(named, obf);
            obfToClass.put(obf, named);
        }
        // "owner name desc" in official names; a field also carries its type (an obfuscated class may hold several fields of one name)
        Map<String, String> memberNames = new HashMap<>();
        String owner = null;
        for (String l : mojang) {
            if (l.isEmpty() || l.charAt(0) == '#') continue;
            if (l.charAt(0) != ' ') {
                owner = l.substring(l.indexOf(" -> ") + 4, l.length() - 1).replace('.', '/');
                continue;
            }
            String s = l.strip();
            int at = s.lastIndexOf(" -> ");
            String obf = s.substring(at + 4);
            s = s.substring(0, at);
            int paren = s.indexOf('(');
            int space = paren < 0 ? s.indexOf(' ') : s.lastIndexOf(' ', paren);
            String type = s.substring(s.lastIndexOf(':', space) + 1, space);
            if (paren < 0) memberNames.put(owner + " " + obf + " " + descriptor(type, classToObf), s.substring(space + 1));
            else {
                StringBuilder d = new StringBuilder("(");
                String params = s.substring(paren + 1, s.indexOf(')', paren));
                if (!params.isEmpty()) for (String p : params.split(",")) d.append(descriptor(p, classToObf));
                memberNames.put(owner + " " + obf + " " + d.append(')').append(descriptor(type, classToObf)), s.substring(space + 1, paren));
            }
        }
        Map<String, String> out = new TreeMap<>();
        Map<String, String> obfToIntermediary = new HashMap<>();
        for (String l : tiny) if (l.startsWith("c\t")) obfToIntermediary.put(l.split("\t")[1], l.split("\t")[2]);
        Map<String, Map<String, String>> byId = new HashMap<>(); // id to its names, by descriptor
        int classRows = 0, memberRows = 0, missingClasses = 0, missingMembers = 0, conflicts = 0;
        owner = null;
        for (String l : tiny) {
            String[] a = l.split("\t");
            if (a[0].equals("c")) {
                owner = a[1];
                classRows++;
                String named = obfToClass.get(a[1]);
                if (named == null) missingClasses++;
                else if (!named.equals(a[2])) out.put("c\t" + a[2], named);
            } else if (a.length == 5 && a[0].isEmpty() && (a[1].equals("m") || a[1].equals("f"))) {
                memberRows++;
                String named = memberNames.get(owner + " " + a[3] + " " + a[2]);
                if (named == null) {
                    missingMembers++;
                    continue;
                }
                if (named.equals(a[4])) continue;
                out.putIfAbsent("m\t" + a[4], named);
                byId.computeIfAbsent(a[4], k -> new TreeMap<>()).put(a[2], named);
            }
        }
        for (var e : byId.entrySet()) {
            if (new java.util.HashSet<>(e.getValue().values()).size() < 2) continue;
            conflicts++;
            report.add("two names: " + e.getKey() + " " + e.getValue().values());
            e.getValue().forEach((desc, name) -> out.put("d\t" + e.getKey() + CLASS_IN_DESC.matcher(desc)
                    .replaceAll(m -> java.util.regex.Matcher.quoteReplacement("L" + obfToIntermediary.getOrDefault(m.group(1), m.group(1)) + ";")), name));
        }
        report.add("classes " + classRows + " (" + missingClasses + " without a Mojang name), members " + memberRows + " (" + missingMembers
                + " without a Mojang name), ids with two names " + conflicts + ", rows written " + out.size());
        return out;
    }

    private static final java.util.regex.Pattern CLASS_IN_DESC = java.util.regex.Pattern.compile("L([^;]+);");

    private static String descriptor(String type, Map<String, String> classToObf) {
        int dims = 0;
        while (type.endsWith("[]")) {
            type = type.substring(0, type.length() - 2);
            dims++;
        }
        String d = switch (type) {
            case "void" -> "V";
            case "boolean" -> "Z";
            case "byte" -> "B";
            case "char" -> "C";
            case "short" -> "S";
            case "int" -> "I";
            case "long" -> "J";
            case "float" -> "F";
            case "double" -> "D";
            default -> {
                String internal = type.replace('.', '/');
                yield "L" + classToObf.getOrDefault(internal, internal) + ";";
            }
        };
        return "[".repeat(dims) + d;
    }
}
