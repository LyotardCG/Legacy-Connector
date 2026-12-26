package org.kylebeep.legacyconnector.loader.mapping;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.zip.ZipFile;

/**
 * Writes the name table of a Minecraft release next to a supported one (1.4.5 next to 1.4.7, 1.5.1 next to 1.5.2): the obfuscated names of the neighbour to those of the
 * supported release. Both come with SRG ids ({@code joined.srg} of the neighbour's Forge source zip, {@code legacy/<base>/notch.txt} of the supported release), and an id names
 * the same member in both, so members are joined by id and classes by their MCP name; nothing is guessed. Run by {@code :loader:genNeighbourMappings}, output never committed.
 * Rows ({@code legacyconnector/mappings/<neighbour>/neighbour.tsv}, tab separated):
 * <pre>
 * C class baseClass
 * F owner name baseName
 * M owner name desc baseName
 * </pre>
 * What the supported release does not have keeps its SRG id (a class: its MCP name) as the base name, so it stays unresolved and never becomes another member of the same letter.
 */
public final class NeighbourMappings {
    private NeighbourMappings() {}

    public static String resource(String neighbour) {
        return "legacyconnector/mappings/" + neighbour + "/neighbour.tsv";
    }

    /** args: neighbour id, base id, the neighbour's Forge source zip, output folder. */
    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[3]).resolve(resource(args[0]));
        Files.createDirectories(out.getParent());
        try (ZipFile zip = new ZipFile(args[2]);
                BufferedReader srg = reader(zip.getInputStream(zip.getEntry("forge/fml/conf/joined.srg")));
                BufferedReader base = reader(NeighbourMappings.class.getClassLoader().getResourceAsStream("legacyconnector/legacy/" + args[1] + "/notch.txt"))) {
            int[] counts = new int[4];
            Files.write(out, join(srg, base, counts), StandardCharsets.UTF_8);
            System.out.println(args[0] + " to " + args[1] + ": classes " + counts[0] + " of " + counts[1] + ", members " + counts[2] + " of " + counts[3]);
        }
    }

    private static BufferedReader reader(InputStream in) {
        return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    /** @param counts filled with {classes joined, classes, members joined, members} */
    static List<String> join(BufferedReader srg, BufferedReader base, int[] counts) throws IOException {
        Map<String, String> classes = new HashMap<>(); // simple MCP name to base class (1.4 and 1.5's joined.srg name every class in net/minecraft/src)
        Map<String, String> declared = new HashMap<>(); // baseOwner id to base name
        Map<String, String> byId = new HashMap<>(); // id to its base name, "" when classes spell it differently
        for (String line = base.readLine(); line != null; line = base.readLine()) {
            String[] p = line.split(" ");
            if (p[0].equals("C")) classes.put(simple(p[2]), p[1]);
            else if (p[0].equals("F") || p[0].equals("M")) {
                String id = p[p.length - 1];
                declared.put(p[1] + " " + id, p[2]);
                byId.merge(id, p[2], (a, b) -> a.equals(b) ? a : "");
            }
        }
        TreeSet<String> rows = new TreeSet<>();
        Map<String, String> joined = new HashMap<>();
        List<String> lines = srg.lines().toList();
        for (String line : lines) {
            String[] p = line.split(" ");
            if (!p[0].equals("CL:")) continue; // Minecraft and MinecraftServer keep their names, their members do not
            String to = classes.get(simple(p[2]));
            counts[1]++;
            if (to != null) counts[0]++;
            joined.put(p[1], to);
            rows.add("C\t" + p[1] + "\t" + (to != null ? to : p[2]));
        }
        for (String line : lines) {
            String[] p = line.split(" ");
            boolean method = p[0].equals("MD:");
            if (!method && !p[0].equals("FD:")) continue;
            String owner = p[1].substring(0, p[1].lastIndexOf('/')), name = simple(p[1]), id = simple(p[method ? 3 : 2]);
            if (!joined.containsKey(owner)) continue;
            boolean hasId = id.startsWith("func_") || id.startsWith("field_");
            String to = declared.get(joined.get(owner) + " " + id);
            if (to == null && hasId) to = byId.get(id); // declared by another class of the hierarchy there: an id has one obfuscated name in it
            if (to != null && to.isEmpty()) to = null;
            counts[3]++;
            if (to != null) counts[2]++;
            rows.add((method ? "M\t" + owner + "\t" + name + "\t" + p[2] : "F\t" + owner + "\t" + name) + "\t" + (to != null ? to : id));
        }
        return List.copyOf(rows);
    }

    private static String simple(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
