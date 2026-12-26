package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** An old mod's nested library that a native mod's library shares packages with (Commons Collections and Iris's glsl-transformer) gets names of its own. */
class NestedLibraryClashTest {
    @TempDir
    Path dir;

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (var e : files.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static Map<String, byte[]> unzip(byte[] jar) throws IOException {
        Map<String, byte[]> out = new LinkedHashMap<>();
        ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar));
        for (ZipEntry e; (e = in.getNextEntry()) != null; ) out.put(e.getName(), in.readAllBytes());
        return out;
    }

    private static byte[] text(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static String metadata(String group, String artifact, String path) {
        return "{\"jars\":[{\"identifier\":{\"group\":\"" + group + "\",\"artifact\":\"" + artifact + "\"},\"version\":{\"range\":\"[4,)\",\"artifactVersion\":\"4\"},\"path\":\"" + path + "\"}]}";
    }

    /** The library (two packages, a resource, a service), a second nested library that uses it, and the mod's class, by class file name. */
    private Map<String, byte[]> classes() throws IOException {
        Path src = Files.createDirectories(dir.resolve("src")), out = Files.createDirectories(dir.resolve("out"));
        Map<String, String> sources = Map.of(
                "lib/list/Lists.java", "package lib.list; public class Lists { public static String name() { return \"lists\"; } }",
                "lib/list/util/More.java", "package lib.list.util; public class More { public static String read() throws Exception {"
                        + " return new String(More.class.getResourceAsStream(\"more.txt\").readAllBytes()) + new String(More.class.getResourceAsStream(\"/lib/list/util/more.txt\").readAllBytes()); } }",
                "user/patch/Patch.java", "package user.patch; public class Patch { public static String run() throws Exception { return lib.list.Lists.name() + lib.list.util.More.read()"
                        + " + Class.forName(\"lib.list.Lists\").getName(); } }",
                "mod/Main.java", "package mod; public class Main { public static String run() throws Exception { return user.patch.Patch.run() + lib.list.Lists.class.getPackageName(); } }");
        List<String> args = new java.util.ArrayList<>(List.of("-d", out.toString()));
        for (var s : sources.entrySet()) {
            Path f = src.resolve(s.getKey());
            Files.createDirectories(f.getParent());
            Files.writeString(f, s.getValue());
            args.add(f.toString());
        }
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)));
        Map<String, byte[]> classes = new HashMap<>();
        for (String s : sources.keySet()) {
            String c = s.replace(".java", ".class");
            classes.put(c, Files.readAllBytes(out.resolve(c)));
        }
        return classes;
    }

    private static byte[] manifest(String module) {
        return text("Manifest-Version: 1.0\r\n" + (module == null ? "" : "Automatic-Module-Name: " + module + "\r\n") + "FMLModType: GAMELIBRARY\r\n\r\n");
    }

    private Path mod(Map<String, byte[]> c) throws IOException {
        Map<String, byte[]> lib = new LinkedHashMap<>();
        lib.put("META-INF/MANIFEST.MF", manifest("lib.list"));
        lib.put("META-INF/services/lib.list.Lists", text("lib.list.Lists\n"));
        lib.put("lib/list/Lists.class", c.get("lib/list/Lists.class"));
        lib.put("lib/list/util/More.class", c.get("lib/list/util/More.class"));
        lib.put("lib/list/util/more.txt", text("more"));
        Map<String, byte[]> user = new LinkedHashMap<>();
        user.put("META-INF/MANIFEST.MF", manifest(null));
        user.put("user/patch/Patch.class", c.get("user/patch/Patch.class"));
        Map<String, byte[]> mod = new LinkedHashMap<>();
        mod.put("META-INF/neoforge.mods.toml", text("modLoader=\"javafml\""));
        mod.put("META-INF/jarjar/metadata.json", text(metadata("org.lib", "list", "META-INF/jars/list-4.3.jar")));
        mod.put("META-INF/jars/list-4.3.jar", zip(lib));
        mod.put("META-INF/jars/patch-1.jar", zip(user));
        mod.put("mod/Main.class", c.get("mod/Main.class"));
        mod.put("assets/mod/a.txt", text("a"));
        Path jar = dir.resolve("oldmod-1.jar");
        Files.write(jar, zip(mod));
        return jar;
    }

    /** A native mod nesting a jar with a part of the library, two levels deep like a wrapper jar. */
    private Path nativeMod(Map<String, byte[]> c, String group, String artifact) throws IOException {
        byte[] part = zip(Map.of("other/Tool.class", new byte[] {0}, "lib/list/Lists.class", c.get("lib/list/Lists.class")));
        Path jar = dir.resolve("native-" + artifact + ".jar");
        Files.write(jar, zip(Map.of("META-INF/neoforge.mods.toml", text(""), "META-INF/jarjar/metadata.json", text(metadata(group, artifact, "META-INF/jarjar/tool-3.jar")),
                "META-INF/jarjar/tool-3.jar", part)));
        return jar;
    }

    @Test
    void theOldModKeepsItsLibraryUnderOtherNames() throws Exception {
        Map<String, byte[]> c = classes();
        Path mod = mod(c), other = nativeMod(c, "io.tool", "tool");
        var holders = NestedLibraryClash.holdersOnce(List.of(other));
        assertEquals(Set.of("io.tool:tool"), holders.get().get("lib/list"));

        Path own = NestedLibraryClash.isolate(mod, holders, dir);

        assertFalse(own.equals(mod));
        assertEquals(own, NestedLibraryClash.isolate(mod, holders, dir), "written once");
        Map<String, byte[]> files = unzip(Files.readAllBytes(own));
        assertTrue(new String(files.get("META-INF/jarjar/metadata.json"), StandardCharsets.UTF_8).contains("\"legacyconnector.nested.org.lib\""));
        assertEquals("a", new String(files.get("assets/mod/a.txt"), StandardCharsets.UTF_8));
        Map<String, byte[]> lib = unzip(files.get("META-INF/jars/list-4.3.jar"));
        assertTrue(lib.keySet().stream().noneMatch(n -> n.startsWith("lib/")), lib.keySet().toString());
        assertEquals("legacyconnector.nested.lib.list\n", new String(lib.get("META-INF/services/legacyconnector.nested.lib.list.Lists"), StandardCharsets.UTF_8).replace(".Lists", ""));
        var main = new Manifest(new ByteArrayInputStream(lib.get("META-INF/MANIFEST.MF"))).getMainAttributes();
        assertEquals("legacyconnector.nested.lib.list", main.getValue("Automatic-Module-Name"));
        assertEquals("GAMELIBRARY", main.getValue("FMLModType"));

        // the renamed classes run: calls, resources by relative and absolute path, classes by name
        Path a = dir.resolve("a.jar"), b = dir.resolve("b.jar");
        Files.write(a, files.get("META-INF/jars/list-4.3.jar"));
        Files.write(b, files.get("META-INF/jars/patch-1.jar"));
        try (URLClassLoader loader = new URLClassLoader(new URL[] {own.toUri().toURL(), a.toUri().toURL(), b.toUri().toURL()}, null)) {
            assertEquals("listsmoremorelegacyconnector.nested.lib.list.Listslegacyconnector.nested.lib.list", loader.loadClass("mod.Main").getMethod("run").invoke(null));
        }

        // the modules resolve beside the native one, the untouched ones do not
        Path tool = dir.resolve("tool-3.jar"), old = dir.resolve("list-4.3.jar");
        try (ZipFile zip = new ZipFile(other.toFile())) {
            Files.write(tool, zip.getInputStream(zip.getEntry("META-INF/jarjar/tool-3.jar")).readAllBytes());
        }
        Files.write(old, unzip(Files.readAllBytes(mod)).get("META-INF/jars/list-4.3.jar"));
        resolve(a, tool);
        org.junit.jupiter.api.Assertions.assertThrows(java.lang.module.ResolutionException.class, () -> resolve(old, tool));
    }

    private static void resolve(Path... jars) {
        ModuleFinder finder = ModuleFinder.of(jars);
        Set<String> names = finder.findAll().stream().map(m -> m.descriptor().name()).collect(java.util.stream.Collectors.toSet());
        Configuration.resolve(finder, List.of(ModuleLayer.boot().configuration()), ModuleFinder.of(), names);
    }

    @Test
    void nothingChangesWithoutAClash() throws Exception {
        Map<String, byte[]> c = classes();
        Path mod = mod(c);
        assertSame(mod, NestedLibraryClash.isolate(mod, () -> Map.of(), dir));
        // the same library under the same jar-in-jar id: FML loads one of the two
        assertSame(mod, NestedLibraryClash.isolate(mod, NestedLibraryClash.holdersOnce(List.of(nativeMod(c, "org.lib", "list"))), dir));
        Path plain = dir.resolve("plain.jar");
        Files.write(plain, zip(Map.of("lib/list/Lists.class", c.get("lib/list/Lists.class"))));
        assertSame(plain, NestedLibraryClash.isolate(plain, () -> { throw new AssertionError("asked without a nested jar"); }, dir));
    }
}
