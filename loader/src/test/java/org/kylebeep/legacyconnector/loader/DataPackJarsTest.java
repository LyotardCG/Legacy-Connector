package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The version of a data pack wrapped in a jar. */
class DataPackJarsTest {
    @TempDir
    Path dir;

    private LegacyVersion version(String meta, String... files) throws IOException {
        Path p = Files.createTempFile(dir, "pack", ".jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
            z.putNextEntry(new ZipEntry("pack.mcmeta"));
            z.write(meta.getBytes(StandardCharsets.UTF_8));
            for (String f : files) {
                z.putNextEntry(new ZipEntry(f));
                z.write("{}".getBytes(StandardCharsets.UTF_8));
            }
        }
        try (ZipFile zip = new ZipFile(p.toFile())) {
            return DataPackJars.version(zip);
        }
    }

    @Test
    void thePackFormatNamesTheVersion() throws IOException {
        String biome = "data/minecraft/worldgen/biome/ocean.json";
        assertEquals(LegacyVersion.V1_17_1, version("{\"pack\": {\"pack_format\": 7, \"description\": \"\"}}", biome));
        assertEquals(LegacyVersion.V1_16_5, version("{\"pack\": {\"pack_format\": 6, \"description\": \"\"}}", biome));
        for (int f : new int[] {12, 13, 15}) assertEquals(LegacyVersion.V1_20_1, version(format(f), biome), "format " + f);
        for (int f : new int[] {11, 18, 34, 48}) assertNull(version(format(f), biome), "format " + f);
        assertEquals(LegacyVersion.V1_18_2, version(format(8), biome));
        assertEquals(LegacyVersion.V1_18_2, version(format(9), biome));
        assertEquals(LegacyVersion.V1_19_2, version(format(9), biome, "data/m/worldgen/structure/x.json"), "9 is 1.19.2's resource format too");
        assertEquals(LegacyVersion.V1_19_2, version(format(10), biome));
        assertEquals(LegacyVersion.V1_20_1, version("{\"pack\": {\"pack_format\": 7, \"supported_formats\": [7, 48], \"description\": \"\"}}", biome), "several versions");
        assertEquals(LegacyVersion.V1_19_2, version("{\"pack\": {\"pack_format\": 8, \"supported_formats\": {\"min_inclusive\": 8, \"max_inclusive\": 11}}}", biome));
        assertNull(version("{\"pack\": {\"pack_format\": 7, \"description\": \"\"}}", biome, "data/m/worldgen/placed_feature/x.json"), "a number left behind");
        assertNull(version("{\"pack\": {\"pack_format\": 7, \"description\": \"\"}}", "assets/m/lang/en_us.json"), "no data");
        assertNull(version("not json", biome));
    }

    private static String format(int f) {
        return "{\"pack\": {\"pack_format\": " + f + ", \"description\": \"\"}}";
    }

    private static final String MODS = "loaderVersion = '[40,)'\nlicense = 'x'\nmods = [\n\t{ modId = 'wrapped', version = '1', displayName = 'Wrapped' }\n]\n";

    private Path wrapped(String name, String meta, String... files) throws IOException {
        Path p = dir.resolve(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
            for (String[] e : new String[][] {{"META-INF/mods.toml", "modLoader = 'lowcodefml'\n" + MODS}, {"META-INF/neoforge.mods.toml", "modLoader = 'javafml'\n" + MODS},
                    {"fabric.mod.json", "{}"}, {"pack.mcmeta", meta}}) {
                z.putNextEntry(new ZipEntry(e[0]));
                z.write(e[1].getBytes(StandardCharsets.UTF_8));
            }
            for (String f : files) z.putNextEntry(new ZipEntry(f));
        }
        return p;
    }

    /** A converter wraps a data pack with metadata for every loader; its NeoForge file names no Minecraft version, and 1.21.1 would not read recipes/. */
    @Test
    void aPackWrappedForEveryLoaderIsHostedInItsOwnVersion() throws IOException {
        LegacyJar jar = LegacyJarInspector.inspect(wrapped("a.jar", format(15), "data/m/recipes/x.json"));
        assertEquals(LegacyVersion.V1_20_1, jar.version);
        assertNull(jar.sourceVersion);
        assertEquals("wrapped", jar.mods.get(0).legacyId);
        assertEquals(LegacyVersion.V1_18_2, LegacyJarInspector.inspect(wrapped("b.jar", format(8), "data/m/recipes/x.json")).sourceVersion);
        assertEquals(LegacyVersion.V1_19_2, LegacyJarInspector.inspect(wrapped("b2.jar", format(10), "data/m/recipes/x.json")).sourceVersion);
        assertNull(LegacyJarInspector.inspect(wrapped("c.jar", format(48), "data/m/recipe/x.json")), "a pack for 1.21.1");
        assertNull(LegacyJarInspector.inspect(wrapped("d.jar", format(15), "data/m/recipes/x.json", "data/m/recipe/x.json")), "both folders: 1.21.1 reads its own");
        // native mods with an old number left in pack.mcmeta
        for (String[] files : new String[][] {{"data/m/worldgen/biome/x.json"}, {"data/m/neoforge/biome_modifier/x.json", "data/m/recipes/x.json"},
                {"data/m/enchantment/x.json"}, {"data/neoforge/data_maps/item/x.json"}, {"data/m/tags/worldgen/biome/x.json"}}) {
            assertNull(LegacyJarInspector.inspect(wrapped("n.jar", format(15), files)), files[0]);
        }
        assertNull(LegacyJarInspector.inspect(wrapped("o.jar", "{\"pack\": {\"pack_format\": 15}, \"overlays\": {\"entries\": [{\"formats\": [16, 57], \"directory\": \"new\"}]}}", "data/m/recipes/x.json")), "an overlay for 1.21.1");
        assertNull(LegacyJarInspector.inspect(wrapped("p.jar", "{\"pack\": {\"pack_format\": 15, \"supported_formats\": 48}}", "data/m/recipes/x.json")));
        // the converter's wrapper class carries only Forge's annotation: a pack for 1.21.1 is still the game's
        assertNull(LegacyJarInspector.inspect(withForgeWrapper("q.jar", format(48), "data/m/recipe/x.json")));
        assertNull(LegacyJarInspector.inspect(withForgeWrapper("r.jar", format(4), "data/m/function/x.mcfunction")), "a number left behind");
        assertEquals(LegacyVersion.V1_20_1, LegacyJarInspector.inspect(withForgeWrapper("s.jar", format(15), "data/m/recipes/x.json")).version);
        assertNull(LegacyJarInspector.inspect(wrapped("e.jar", "{\"pack\": {\"pack_format\": 15, \"supported_formats\": [15, 48]}}", "data/m/recipes/x.json")));
    }

    private Path withForgeWrapper(String name, String meta, String... files) throws IOException {
        Path p = wrapped(name, meta, files);
        var w = new org.objectweb.asm.ClassWriter(0);
        w.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "wrapper/Wrapper", null, "java/lang/Object", null);
        w.visitAnnotation("Lnet/minecraftforge/fml/common/Mod;", true).visit("value", "wrapped");
        w.visitEnd();
        try (var fs = java.nio.file.FileSystems.newFileSystem(p)) {
            Files.createDirectory(fs.getPath("wrapper"));
            Files.write(fs.getPath("wrapper/Wrapper.class"), w.toByteArray());
        }
        return p;
    }
}
