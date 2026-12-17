import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

/**
 * Remaps a Mojang server jar from its obfuscated names to Mojang's official names (the ProGuard file Mojang publishes beside it), so the
 * modern oracle (ModernOracle.java) can ask the game by name. Members are looked up along the class hierarchy (a call through a subclass
 * names the subclass as owner). Classes the mappings do not name (shaded libraries in 1.16.5) are copied unchanged.
 *
 * usage (tools/dev/oracle/build_modern_oracle.sh): java -cp asm:asm-tree:asm-commons RemapMojang.java server.jar server.txt out.jar
 */
public class RemapMojang {
    static final Map<String, String> classes = new HashMap<>();   // obf -> named (internal names)
    static final Map<String, String> fields = new HashMap<>();    // obfOwner.obfName -> named
    static final Map<String, String> methods = new HashMap<>();   // obfOwner.obfName obfDesc -> named
    static final Map<String, String[]> supers = new HashMap<>();  // obf class -> super + interfaces

    public static void main(String[] args) throws Exception {
        List<String> lines = Files.readAllLines(Path.of(args[1]));
        // pass 1: classes
        for (String l : lines) {
            if (l.startsWith("#") || l.isBlank() || l.startsWith(" ")) continue;
            String[] p = l.substring(0, l.length() - 1).split(" -> ");
            classes.put(p[1].replace('.', '/'), p[0].replace('.', '/'));
        }
        Map<String, String> reverse = new HashMap<>();
        classes.forEach((o, n) -> reverse.put(n, o));
        // pass 2: members
        String owner = null;
        for (String l : lines) {
            if (l.startsWith("#") || l.isBlank()) continue;
            if (!l.startsWith(" ")) {
                owner = l.substring(0, l.length() - 1).split(" -> ")[1].replace('.', '/');
                continue;
            }
            String s = l.trim();
            String[] p = s.split(" -> ");
            String obf = p[1];
            String left = p[0];
            int paren = left.indexOf('(');
            if (paren < 0) { // field: "type name"
                String name = left.substring(left.lastIndexOf(' ') + 1);
                fields.put(owner + "." + obf, name);
            } else {
                String head = left.substring(0, paren);
                while (Character.isDigit(head.charAt(0)) || head.charAt(0) == ':') head = head.substring(head.indexOf(':') + 1);
                String[] ht = head.split(" ");
                String ret = ht[0], name = ht[1];
                String argList = left.substring(paren + 1, left.indexOf(')'));
                StringBuilder d = new StringBuilder("(");
                if (!argList.isEmpty()) for (String a : argList.split(",")) d.append(desc(a, reverse));
                d.append(')').append(desc(ret, reverse));
                methods.put(owner + "." + obf + " " + d, name);
            }
        }
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(args[0])) {
            for (var e = zip.entries(); e.hasMoreElements(); ) {
                ZipEntry en = e.nextElement();
                if (en.isDirectory()) continue;
                byte[] b = zip.getInputStream(en).readAllBytes();
                entries.put(en.getName(), b);
                if (en.getName().endsWith(".class")) {
                    ClassReader r = new ClassReader(b);
                    String[] sup = new String[r.getInterfaces().length + 1];
                    sup[0] = r.getSuperName();
                    System.arraycopy(r.getInterfaces(), 0, sup, 1, r.getInterfaces().length);
                    supers.put(r.getClassName(), sup);
                }
            }
        }
        Remapper rm = new Remapper() {
            @Override public String map(String internalName) {
                String n = classes.get(internalName);
                if (n != null) return n;
                int d = internalName.lastIndexOf('$');
                if (d > 0 && classes.containsKey(internalName.substring(0, d))) return map(internalName.substring(0, d)) + internalName.substring(d);
                return internalName;
            }
            @Override public String mapFieldName(String owner, String name, String descriptor) {
                String n = lookup(owner, name, null, new HashSet<>());
                return n != null ? n : name;
            }
            @Override public String mapMethodName(String owner, String name, String descriptor) {
                if (name.startsWith("<")) return name;
                String n = lookup(owner, name, descriptor, new HashSet<>());
                return n != null ? n : name;
            }
            @Override public String mapRecordComponentName(String owner, String name, String descriptor) {
                return mapFieldName(owner, name, descriptor);
            }
        };
        int n = 0;
        try (JarOutputStream out = new JarOutputStream(new FileOutputStream(args[2]))) {
            for (var en : entries.entrySet()) {
                String name = en.getKey();
                if (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA"))) continue;
                byte[] b = en.getValue();
                if (name.endsWith(".class")) {
                    ClassReader r = new ClassReader(b);
                    ClassWriter w = new ClassWriter(0);
                    r.accept(new ClassRemapper(w, rm), 0);
                    b = w.toByteArray();
                    name = rm.map(r.getClassName()) + ".class";
                    n++;
                }
                out.putNextEntry(new JarEntry(name));
                out.write(b);
                out.closeEntry();
            }
        }
        System.out.println("remapped " + n + " classes (" + classes.size() + " named) -> " + args[2]);
    }

    static String lookup(String owner, String name, String desc, Set<String> seen) {
        if (owner == null || !seen.add(owner)) return null;
        String n = desc == null ? fields.get(owner + "." + name) : methods.get(owner + "." + name + " " + desc);
        if (n != null) return n;
        String[] s = supers.get(owner);
        if (s == null) return null;
        for (String p : s) {
            n = lookup(p, name, desc, seen);
            if (n != null) return n;
        }
        return null;
    }

    static String desc(String type, Map<String, String> reverse) {
        int dims = 0;
        while (type.endsWith("[]")) { dims++; type = type.substring(0, type.length() - 2); }
        String d = switch (type) {
            case "int" -> "I"; case "long" -> "J"; case "float" -> "F"; case "double" -> "D"; case "boolean" -> "Z";
            case "byte" -> "B"; case "char" -> "C"; case "short" -> "S"; case "void" -> "V";
            default -> "L" + reverse.getOrDefault(type.replace('.', '/'), type.replace('.', '/')) + ";";
        };
        return "[".repeat(dims) + d;
    }
}
