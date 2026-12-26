package org.kylebeep.legacyconnector.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A plain library nested in a translated jar whose packages another library of the pack has too: two modules with one package, and the game does not start
 * ("Modules glsl.transformer.pre3 and org.apache.commons.collections4 export package ... to module ..."). Iris 1.8 nests glsl-transformer, which holds a part of
 * Commons Collections, and an old mod may nest the whole library. Neither copy can stand in for the other, so the old mod keeps its own under names of its
 * own ({@link #ROOT}): the library, everything in the same jar that uses it, its module name and its jar-in-jar id. The same library under the same jar-in-jar id
 * is no clash (FML loads one of the two). Decided at each start, since it depends on the installed native mods; the translation in the cache stays as it is.
 */
final class NestedLibraryClash {
    private NestedLibraryClash() {}

    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    static final String ROOT = "legacyconnector/nested/";
    private static final String MODULE = "legacyconnector.nested.";
    private static final String METADATA = "META-INF/jarjar/metadata.json";
    /** Part of the file name of what {@link #isolate} writes: raise it when the output changes. */
    private static final String FORMAT = "1";

    /** A nested jar: its jar-in-jar id (group:artifact, else its file name), the packages with classes, whether it is a mod. */
    record Library(String path, String id, Set<String> packages, boolean mod) {}

    /** package (slash form) -> the ids of the native mods and nested libraries that hold it. */
    static Map<String, Set<String>> holders(List<Path> nativeModArchives) {
        Map<String, Set<String>> out = new HashMap<>();
        for (Path archive : nativeModArchives) {
            try (InputStream in = Files.newInputStream(archive)) {
                hold(scan(new ZipInputStream(in), "mod:" + archive.getFileName(), "mod:" + archive.getFileName(), 0), out);
            } catch (IOException | RuntimeException e) {
                // an unreadable archive bundles nothing we can see
            }
        }
        return out;
    }

    /** {@link #holders}, read when first asked. */
    static Supplier<Map<String, Set<String>>> holdersOnce(List<Path> nativeModArchives) {
        return new Supplier<>() {
            private Map<String, Set<String>> read;

            @Override
            public Map<String, Set<String>> get() {
                if (read == null) read = holders(nativeModArchives);
                return read;
            }
        };
    }

    private static void hold(List<Library> libraries, Map<String, Set<String>> out) {
        for (Library l : libraries) for (String p : l.packages()) out.computeIfAbsent(p, k -> new HashSet<>()).add(l.id());
    }

    /** The jar itself first, then every jar nested in it, at any depth up to four. */
    private static List<Library> scan(ZipInputStream in, String path, String id, int depth) throws IOException {
        Set<String> packages = new HashSet<>();
        Map<String, byte[]> nested = new LinkedHashMap<>();
        Map<String, String> ids = Map.of();
        boolean mod = false;
        ArchiveBudget budget = ArchiveBudget.inMemory();
        for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
            String n = e.getName();
            if (BundledLibraries.isNestedLibraryJar(n) && depth < 4) nested.put(n, budget.read(in));
            else if (n.equals(METADATA)) ids = ids(budget.read(in));
            else if (modFile(n)) mod = true;
            else if (n.endsWith(".class") && !n.startsWith("META-INF/") && n.indexOf('/') > 0) packages.add(n.substring(0, n.lastIndexOf('/')));
        }
        List<Library> out = new java.util.ArrayList<>();
        out.add(new Library(path, id, packages, mod));
        for (var e : nested.entrySet()) {
            out.addAll(scan(new ZipInputStream(new ByteArrayInputStream(e.getValue())), e.getKey(), idOf(e.getKey(), ids), depth + 1));
        }
        return out;
    }

    private static boolean modFile(String n) {
        return n.equals("META-INF/mods.toml") || n.equals("META-INF/neoforge.mods.toml") || n.equals("fabric.mod.json") || n.equals("mcmod.info");
    }

    private static String idOf(String path, Map<String, String> ids) {
        return ids.getOrDefault(path, path.substring(path.lastIndexOf('/') + 1));
    }

    private static Map<String, String> ids(byte[] metadata) {
        Map<String, String> out = new HashMap<>();
        try {
            for (JsonElement el : JsonParser.parseString(new String(metadata, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("jars")) {
                JsonObject jar = el.getAsJsonObject(), id = jar.getAsJsonObject("identifier");
                out.put(jar.get("path").getAsString(), id.get("group").getAsString() + ":" + id.get("artifact").getAsString());
            }
        } catch (RuntimeException e) {
            // FML reads nothing from it either
        }
        return out;
    }

    /**
     * {@code jar}, or a copy of it in {@code cacheDir} whose clashing libraries have names of their own. {@code holders} is asked only when the jar nests a
     * plain library. Never fails the start: a jar that cannot be read or written is loaded as it is.
     */
    static Path isolate(Path jar, Supplier<Map<String, Set<String>>> holders, Path cacheDir) {
        try {
            Map<String, byte[]> nested = new LinkedHashMap<>();
            Map<String, String> ids = Map.of();
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                ArchiveBudget budget = ArchiveBudget.inMemory();
                for (var en = zip.entries(); en.hasMoreElements(); ) {
                    ZipEntry e = en.nextElement();
                    if (!BundledLibraries.isNestedLibraryJar(e.getName())) continue;
                    try (InputStream in = zip.getInputStream(e)) {
                        nested.put(e.getName(), budget.read(in));
                    }
                }
                if (nested.isEmpty()) return jar;
                ZipEntry metadata = zip.getEntry(METADATA);
                if (metadata != null) try (InputStream in = zip.getInputStream(metadata)) {
                    ids = ids(budget.read(in));
                }
            }
            Map<String, Set<String>> clashes = new LinkedHashMap<>(); // nested jar -> its packages
            for (var e : nested.entrySet()) {
                String id = idOf(e.getKey(), ids);
                Library own = scan(new ZipInputStream(new ByteArrayInputStream(e.getValue())), e.getKey(), id, 4).get(0);
                if (own.mod() || own.packages().isEmpty()) continue;
                for (String p : own.packages()) {
                    Set<String> others = holders.get().get(p);
                    if (others == null || others.stream().allMatch(id::equals)) continue;
                    clashes.put(e.getKey(), own.packages());
                    LOG.info("Legacy Connector: {} keeps its own copy of {} under other names: {} holds {} too",
                            jar.getFileName(), e.getKey().substring(e.getKey().lastIndexOf('/') + 1), others, p.replace('/', '.'));
                    break;
                }
            }
            if (clashes.isEmpty()) return jar;
            String name = jar.getFileName().toString();
            Path out = cacheDir.resolve(name.substring(0, name.length() - 4) + "-own" + key(jar, clashes.keySet()) + ".jar");
            if (!Files.isRegularFile(out)) write(jar, nested, clashes, out);
            return out;
        } catch (IOException | RuntimeException e) {
            LOG.warn("Legacy Connector: the nested libraries of {} stay as they are", jar.getFileName(), e);
            return jar;
        }
    }

    private static String key(Path jar, Set<String> libraries) throws IOException {
        var md = SplitPackageResolver.sha256();
        md.update((FORMAT + "|" + Files.size(jar) + "|" + Files.getLastModifiedTime(jar).toMillis() + "|" + new TreeSet<>(libraries)).getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(md.digest()).substring(0, 8);
    }

    private static void write(Path jar, Map<String, byte[]> nested, Map<String, Set<String>> clashes, Path out) throws IOException {
        Names names = new Names();
        for (var c : clashes.entrySet()) names.add(nested.get(c.getKey()), c.getKey(), c.getValue());
        Path tmp = Files.createTempFile(out.toAbsolutePath().getParent(), "own-", ".tmp");
        try {
            try (ZipFile zip = new ZipFile(jar.toFile()); OutputStream file = Files.newOutputStream(tmp); ZipOutputStream zos = new ZipOutputStream(file)) {
                ArchiveBudget budget = new ArchiveBudget();
                for (var en = zip.entries(); en.hasMoreElements(); ) {
                    ZipEntry e = en.nextElement();
                    String n = e.getName();
                    byte[] data;
                    try (InputStream in = zip.getInputStream(e)) {
                        data = budget.read(in);
                    }
                    if (nested.containsKey(n)) data = names.jar(data, clashes.containsKey(n) ? n : null);
                    else if (n.equals(METADATA)) data = metadata(data, clashes.keySet());
                    else if (n.endsWith(".class")) data = names.classFile(data);
                    put(zos, n, data);
                }
            }
            Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static void put(ZipOutputStream zos, String name, byte[] data) throws IOException {
        ZipEntry z = new ZipEntry(name);
        z.setTime(315532800000L);
        zos.putNextEntry(z);
        zos.write(data);
        zos.closeEntry();
    }

    private static byte[] metadata(byte[] json, Set<String> renamed) {
        JsonObject root = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray jars = root.getAsJsonArray("jars");
        if (jars != null) for (JsonElement el : jars) {
            JsonObject jar = el.getAsJsonObject();
            if (!jar.has("path") || !renamed.contains(jar.get("path").getAsString()) || !jar.has("identifier")) continue;
            JsonObject id = jar.getAsJsonObject("identifier");
            id.addProperty("group", MODULE + id.get("group").getAsString());
        }
        return root.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** What moves under {@link #ROOT}: the packages, classes and files of the clashing libraries, and their module names. */
    static final class Names extends Remapper {
        private final Set<String> packages = new HashSet<>();
        /** Classes (without .class) and other files of those packages. */
        private final Set<String> members = new HashSet<>();
        private final Map<String, String> modules = new HashMap<>();
        /** The module name a renamed jar without a module description gets in its manifest. */
        private final Map<String, String> manifestNames = new HashMap<>();
        private List<byte[]> marks = List.of();

        void add(byte[] jar, String path, Set<String> ofLibrary) throws IOException {
            packages.addAll(ofLibrary);
            String declared = null, described = null;
            ArchiveBudget budget = ArchiveBudget.inMemory();
            ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar));
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                String n = e.getName();
                if (n.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                    declared = new Manifest(new ByteArrayInputStream(budget.read(in))).getMainAttributes().getValue("Automatic-Module-Name");
                } else if (n.endsWith("module-info.class")) {
                    var node = new org.objectweb.asm.tree.ClassNode();
                    new ClassReader(budget.read(in)).accept(node, 0);
                    if (node.module != null) described = node.module.name;
                } else if (!e.isDirectory() && moved(n)) {
                    members.add(n.endsWith(".class") ? n.substring(0, n.length() - 6) : n);
                }
            }
            if (described != null) modules.put(described, MODULE + described);
            else {
                if (declared != null) modules.put(declared, MODULE + declared);
                manifestNames.put(path, MODULE + (declared != null ? declared : fromFile(path)));
            }
            // the shortest packages: a class that names none of them needs no look at its instructions
            Set<String> roots = new TreeSet<>();
            for (String p : new TreeSet<>(packages)) if (roots.stream().noneMatch(r -> p.startsWith(r + "/"))) roots.add(p);
            marks = roots.stream().flatMap(r -> java.util.stream.Stream.of(r, r.replace('/', '.'))).map(s -> s.getBytes(StandardCharsets.UTF_8)).toList();
        }

        private static String fromFile(String path) {
            String s = path.substring(path.lastIndexOf('/') + 1, path.length() - 4).replaceAll("-[0-9].*", "").replaceAll("[^A-Za-z0-9]+", ".");
            StringBuilder out = new StringBuilder();
            for (String part : s.split("\\.")) if (!part.isEmpty()) out.append(out.isEmpty() ? "" : ".").append(Character.isDigit(part.charAt(0)) ? "_" : "").append(part);
            return out.isEmpty() ? "library" : out.toString();
        }

        /** Whether the file lies in a moved package. */
        private boolean moved(String file) {
            int slash = file.lastIndexOf('/');
            return slash > 0 && packages.contains(file.substring(0, slash));
        }

        @Override
        public String map(String internal) {
            // an inner class is in its outer class's package; a class the library lacks is still asked where the library is
            return moved(internal) ? ROOT + internal : internal;
        }

        @Override
        public String mapPackageName(String name) {
            return packages.contains(name) ? ROOT + name : name;
        }

        @Override
        public String mapModuleName(String name) {
            return modules.getOrDefault(name, name);
        }

        /** A string that names a class or a file of the library ({@code Class.forName}, a resource path, a service). */
        @Override
        public Object mapValue(Object value) {
            return value instanceof String s ? string(s) : super.mapValue(value);
        }

        String string(String s) {
            if (s.length() < 3) return s;
            if (members.contains(s)) return ROOT + s;
            if (s.charAt(0) == '/' && members.contains(s.substring(1))) return "/" + ROOT + s.substring(1);
            return s.indexOf('.') > 0 && s.indexOf('/') < 0 && members.contains(s.replace('.', '/')) ? ROOT.replace('/', '.') + s : s;
        }

        byte[] classFile(byte[] data) {
            if (marks.stream().noneMatch(m -> contains(data, m))) return data;
            ClassWriter cw = new ClassWriter(0);
            new ClassReader(data).accept(new ClassRemapper(cw, this), 0);
            return cw.toByteArray();
        }

        /** A nested jar: its classes and service files follow the renames; {@code path} is its name when it is itself one of the renamed libraries, else null. */
        byte[] jar(byte[] data, String path) throws IOException {
            Map<String, byte[]> out = new LinkedHashMap<>();
            ArchiveBudget budget = ArchiveBudget.inMemory();
            boolean changed = path != null;
            ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(data));
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                String n = e.getName();
                byte[] bytes = budget.read(in);
                byte[] now = bytes;
                String name = n;
                if (n.endsWith(".class")) now = classFile(bytes);
                else if (n.startsWith("META-INF/services/") && !e.isDirectory()) {
                    String text = new String(bytes, StandardCharsets.UTF_8);
                    String mapped = text.lines().map(l -> string(l.strip())).collect(java.util.stream.Collectors.joining("\n", "", "\n"));
                    if (!mapped.strip().equals(text.strip())) now = mapped.getBytes(StandardCharsets.UTF_8);
                    name = "META-INF/services/" + string(n.substring("META-INF/services/".length()));
                }
                if (path != null) {
                    String versions = n.startsWith("META-INF/versions/") ? n.substring(0, n.indexOf('/', 18) + 1) : "";
                    String inside = n.substring(versions.length());
                    if (e.isDirectory() ? !inside.startsWith("META-INF/") && !inside.isEmpty() : moved(inside)) name = versions + ROOT + inside;
                    if (manifestNames.containsKey(path) && n.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                        Manifest manifest = new Manifest(new ByteArrayInputStream(bytes));
                        Attributes main = manifest.getMainAttributes();
                        if (main.getValue(Attributes.Name.MANIFEST_VERSION) == null) main.put(Attributes.Name.MANIFEST_VERSION, "1.0");
                        main.putValue("Automatic-Module-Name", manifestNames.get(path));
                        ByteArrayOutputStream text = new ByteArrayOutputStream();
                        manifest.write(text);
                        now = text.toByteArray();
                    }
                }
                changed |= now != bytes || !name.equals(n);
                out.put(name, now);
            }
            if (!changed) return data;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(data.length);
            try (ZipOutputStream zos = new ZipOutputStream(bytes)) {
                for (var e : out.entrySet()) put(zos, e.getKey(), e.getValue());
            }
            return bytes.toByteArray();
        }

        private static boolean contains(byte[] data, byte[] mark) {
            outer:
            for (int i = 0, end = data.length - mark.length; i <= end; i++) {
                if (data[i] != mark[0]) continue;
                for (int k = 1; k < mark.length; k++) if (data[i + k] != mark[k]) continue outer;
                return true;
            }
            return false;
        }
    }
}
