package org.kylebeep.legacyconnector.loader.mapping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The order the game's classes declared their fields in, for each version of the in-place pipeline: Mojang's mappings list a class's fields as the class
 * declares them. Mods take a private field by its position ({@code RecipeManager.class.getDeclaredFields()[2]}), and 1.21.1 declares others.
 *
 * <p>Built locally from the downloaded mappings, never committed. Arguments: output file, the forward tables' folder, then {@code version=client.txt} from
 * the oldest version on. One line per class and field list: the versions that had it, the class and the fields by the names the forward stages give them
 * (a class or field without such a row keeps its own), separated by tabs, the fields by spaces.</p>
 */
public final class FieldOrderTable {
    private FieldOrderTable() {}

    public static void main(String[] args) throws IOException {
        Path forward = Path.of(args[1]);
        List<String> versions = new ArrayList<>();
        List<Path> files = new ArrayList<>();
        for (int i = 2; i < args.length; i++) {
            int eq = args[i].indexOf('=');
            versions.add(args[i].substring(0, eq));
            files.add(Path.of(args[i].substring(eq + 1)));
        }
        List<Map<String, String>> classes = new ArrayList<>(), fields = new ArrayList<>();
        for (String v : versions) {
            classes.add(classRenames(lines(forward.resolve(v).resolve("mc-classes.tsv"))));
            fields.add(fieldRenames(lines(forward.resolve(v).resolve("mc-fields.tsv"))));
        }
        Map<String, List<String>> out = new TreeMap<>();   // class + fields -> versions
        for (int i = 0; i < versions.size(); i++) {
            for (var e : read(Files.readAllLines(files.get(i), StandardCharsets.UTF_8)).entrySet()) {
                String owner = e.getKey();
                for (int s = i; s < versions.size(); s++) owner = classes.get(s).getOrDefault(owner, owner);
                StringBuilder names = new StringBuilder();
                for (String f : e.getValue()) {
                    String name = f;
                    for (int s = i; s < versions.size(); s++) {
                        String to = fields.get(s).get(owner + " " + f);
                        if (to == null) continue;
                        name = to;
                        break;
                    }
                    names.append(names.isEmpty() ? "" : " ").append(name);
                }
                out.computeIfAbsent(owner + "\t" + names, k -> new ArrayList<>()).add(versions.get(i));
            }
        }
        StringBuilder text = new StringBuilder();
        out.forEach((k, v) -> text.append(String.join(",", v)).append('\t').append(k).append('\n'));
        Path target = Path.of(args[0]);
        Files.createDirectories(target.toAbsolutePath().getParent());
        Files.writeString(target, text);
    }

    /** The fields of each game class of a ProGuard mapping, in its order; classes with fewer than two are left out. */
    static Map<String, List<String>> read(List<String> mapping) {
        Map<String, List<String>> out = new HashMap<>();
        List<String> current = null;
        String owner = null;
        for (String l : mapping) {
            if (l.isEmpty() || l.charAt(0) == '#') continue;
            if (l.charAt(0) != ' ') {
                if (current != null && current.size() > 1) out.put(owner, current);
                String name = l.substring(0, l.indexOf(" -> "));
                owner = name.replace('.', '/');
                current = name.startsWith("net.minecraft.") || name.startsWith("com.mojang.blaze3d.") ? new ArrayList<>() : null;
            } else if (current != null && l.indexOf('(') < 0) {
                String field = l.substring(l.lastIndexOf(' ', l.indexOf(" -> ") - 1) + 1, l.indexOf(" -> "));
                current.add(field);
            }
        }
        if (current != null && current.size() > 1) out.put(owner, current);
        return out;
    }

    /** Rows that give a class another name of the game; a stand-in of the layer declares no field of the game's. */
    static Map<String, String> classRenames(List<String> rows) {
        Map<String, String> out = new HashMap<>();
        for (String l : rows) {
            String[] c = l.split("\t", -1);
            if (c.length >= 2 && (c[1].startsWith("net/minecraft/") || c[1].startsWith("com/mojang/blaze3d/"))) out.putIfAbsent(c[0], c[1]);
        }
        return out;
    }

    /** {@code owner name -> new name} of the rows that rename a field within its class. */
    static Map<String, String> fieldRenames(List<String> rows) {
        Map<String, String> out = new HashMap<>();
        for (String l : rows) {
            String[] c = l.split("\t", -1);
            if (c.length >= 4 && !c[3].isEmpty() && !c[3].equals("-") && c[3].indexOf('.') < 0 && c[3].indexOf('/') < 0) out.putIfAbsent(c[0] + " " + c[1], c[3]);
        }
        return out;
    }

    private static List<String> lines(Path file) throws IOException {
        List<String> out = new ArrayList<>();
        if (Files.isRegularFile(file)) {
            for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) if (!l.isBlank() && l.charAt(0) != '#') out.add(l);
        }
        return out;
    }
}
