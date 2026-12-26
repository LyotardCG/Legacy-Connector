package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.mapping.SrgMojangTable;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** A jar without a usable {@code minecraft} range belongs to the version whose table has all the SRG ids its classes name. */
class SrgIdVersionTest {
    /** Ids that only 1.17.1, only 1.20.1, and every version from 1.17.1 to 1.20.1 has, taken from the tables themselves. */
    private static String only1171, other1171, only1201, other1201, shared, upTo1182, from1192, in1182Only, only1192, other1192;
    /** Ids of every version, enough for one more to decide. */
    private static List<String> context;

    @TempDir
    Path dir;

    @BeforeAll
    static void ids() throws IOException {
        Predicate<String> in1201 = SrgMojangTable.load()::containsKey, in1182 = id -> SrgMojangTable.has("1.18.2", id), in1192 = id -> SrgMojangTable.has("1.19.2", id),
                in1171 = id -> SrgMojangTable.has("1.17.1", id);
        only1171 = first("1.17.1", in1182.or(in1192).or(in1201).negate());
        other1171 = first("1.17.1", in1182.or(in1192).or(in1201).or(only1171::equals).negate());
        only1201 = first("1.20.1", in1171.or(in1182).or(in1192).negate());
        other1201 = first("1.20.1", in1171.or(in1182).or(in1192).or(only1201::equals).negate());
        shared = first("1.17.1", in1182.and(in1192).and(in1201));
        upTo1182 = first("1.17.1", in1182.and(in1192.or(in1201).negate()));
        from1192 = first("1.20.1", in1192.and(in1171.or(in1182).negate()));
        in1182Only = first("1.18.2", in1171.or(in1192).or(in1201).negate());
        only1192 = first("1.19.2", in1171.or(in1182).or(in1201).negate());
        other1192 = first("1.19.2", in1171.or(in1182).or(in1201).or(only1192::equals).negate());
        context = all("1.17.1", in1182.and(in1192).and(in1201)).limit(40).toList();
    }

    private static String first(String version, Predicate<String> test) throws IOException {
        return all(version, test).findFirst().orElseThrow();
    }

    private static java.util.stream.Stream<String> all(String version, Predicate<String> test) throws IOException {
        try (var in = SrgIdVersion.class.getClassLoader().getResourceAsStream("legacyconnector/mappings/" + version + "/srg-mojang.tsv")) {
            assertNotNull(in, "table of " + version);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().map(l -> l.substring(0, l.indexOf('\t'))).filter(id -> id.startsWith("m_")).filter(test);
        }
    }

    private Path jar(String name, String toml, String... ids) throws IOException {
        return jar(name, toml, null, -1, ids);
    }

    /** {@code uses}: a class the code names; {@code pack}: the format in {@code pack.mcmeta}. */
    private Path jar(String name, String toml, String uses, int pack, String... ids) throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Example", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "call", "()V", null, null);
        mv.visitCode();
        for (String id : ids) mv.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/Util", id, "()V", false);
        if (uses != null) {
            mv.visitTypeInsn(Opcodes.NEW, uses);
            mv.visitInsn(Opcodes.POP);
            mv.visitTypeInsn(Opcodes.NEW, "net/minecraft/world/level/Level");
            mv.visitInsn(Opcodes.POP);
        }
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        Path p = dir.resolve(name);
        Files.createDirectories(p.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("example/Example.class"));
            out.write(cw.toByteArray());
            out.closeEntry();
            if (pack >= 0) {
                out.putNextEntry(new ZipEntry("pack.mcmeta"));
                out.write(("{\"pack\": {\"description\": \"x\", \"pack_format\": " + pack + "}}").getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
            if (toml != null) {
                out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
                out.write(toml.getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return p;
    }

    private static LegacyVersion better(Path jar, LegacyVersion chosen, String mc, int forge) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            SrgIdVersion.Found found = SrgIdVersion.better(zip, jar, chosen, mc, forge);
            return found == null ? null : found.version();
        }
    }

    @Test
    void theIdsCorrectAVersionThatLacksThem() throws IOException {
        Path jar = jar("mod.jar", null, shared, only1171, other1171);
        for (LegacyVersion chosen : List.of(LegacyVersion.V1_18_2, LegacyVersion.V1_19_2, LegacyVersion.V1_20_1))
            assertEquals(LegacyVersion.V1_17_1, better(jar, chosen, null, -1), chosen.id());
        assertNull(better(jar, LegacyVersion.V1_17_1, null, -1));
        assertEquals(LegacyVersion.V1_20_1, better(jar("new.jar", null, only1201, other1201), LegacyVersion.V1_19_2, "*", -1));
    }

    @Test
    void aRangeThatNamesTheVersionAndIdsOfNoSingleVersionChangeNothing() throws IOException {
        assertNull(better(jar("mod.jar", null, only1171, other1171), LegacyVersion.V1_19_2, "[1.19.2]", 43));
        assertNull(better(jar("both.jar", null, only1171, other1171, only1201, other1201), LegacyVersion.V1_19_2, null, -1), "code for several versions");
        assertNull(better(jar("one.jar", null, shared, only1171), LegacyVersion.V1_19_2, null, -1), "one id is not enough");
        assertNull(better(jar("none.jar", null), LegacyVersion.V1_19_2, null, -1), "no ids");
        assertNull(better(jar("older.jar", null, only1171, other1171, "func_1_a"), LegacyVersion.V1_20_1, null, -1), "code for 1.16.5 as well");
    }

    @Test
    void theFileNameThenTheFolderDecideBetweenVersionsThatFit() throws IOException {
        assertNull(better(jar("mod-1.18.jar", null, shared), LegacyVersion.V1_19_2, null, -1), "the mod's own version");
        assertEquals(LegacyVersion.V1_17_1, better(jar("mod-1.17.1-2.0.jar", null, shared), LegacyVersion.V1_19_2, null, -1));
        assertEquals(LegacyVersion.V1_17_1, better(jar("1.18.2/mod-1.17.1-2.0.jar", null, shared), LegacyVersion.V1_18_2, null, -1), "moved there by an earlier guess of the layer");
        assertEquals(LegacyVersion.V1_18_2, better(jar("1.18.2/mod.jar", null, shared), LegacyVersion.V1_19_2, null, -1));
        assertNull(better(jar("later-1.17.1-2.0.jar", null, shared), LegacyVersion.V1_19_2, null, 43), "it asks for a Forge 1.17.1 never had");
    }

    @Test
    void theInspectorAsksIt() throws IOException {
        String toml = "modLoader=\"javafml\"\nloaderVersion=\"[20,)\"\nlicense=\"x\"\n[[mods]]\nmodId=\"example\"\nversion=\"1\"\n";
        assertEquals(LegacyVersion.V1_17_1, LegacyJarInspector.inspect(jar("plain.jar", toml, shared, only1171, other1171)).sourceVersion);
        assertNull(LegacyJarInspector.inspect(jar("plain2.jar", toml, shared, only1201, other1201)).sourceVersion);
    }

    @Test
    void betweenVersionsThatHaveAllIdsTheClassesDecideThenThePackFormat() throws IOException {
        String old = "net/minecraftforge/fmllegacy/RegistryObject";
        assertEquals(LegacyVersion.V1_17_1, better(jar("a.jar", null, old, -1, upTo1182), LegacyVersion.V1_16_5, "[1.16.3]", 34), "Forge 37's package");
        assertEquals(LegacyVersion.V1_18_2, better(jar("b.jar", null, upTo1182), LegacyVersion.V1_16_5, "[1.16.3]", 34), "the newest");
        assertEquals(LegacyVersion.V1_17_1, better(jar("c.jar", null, null, 7, upTo1182), LegacyVersion.V1_16_5, null, 34));
        assertEquals(LegacyVersion.V1_17_1, better(jar("range.jar", null, upTo1182), LegacyVersion.V1_16_5, "[1.17,1.18)", 34), "the declared range before the newest");
        assertEquals(LegacyVersion.V1_17_1, better(jar("1.18.2/moved-1.17.1-2.0.jar", null, upTo1182), LegacyVersion.V1_16_5, null, 34), "the file name before the folder");
        List<String> ids = new java.util.ArrayList<>(context);
        ids.add(from1192);
        String[] later = ids.toArray(String[]::new);
        assertEquals(LegacyVersion.V1_19_2, better(jar("d.jar", null, null, 9, later), LegacyVersion.V1_18_2, null, 40));
        assertEquals(LegacyVersion.V1_20_1, better(jar("e.jar", null, null, 15, later), LegacyVersion.V1_18_2, null, 40));
        assertEquals(LegacyVersion.V1_20_1, better(jar("f.jar", null, "net/minecraft/client/gui/GuiGraphics", 9, later), LegacyVersion.V1_18_2, null, 40));
        assertEquals(LegacyVersion.V1_19_2, better(jar("g-1.19-1.0.jar", null, from1192), LegacyVersion.V1_16_5, null, 33), "one id is enough where the chosen version has none");
        assertNull(better(jar("h-1.17.1.jar", null, "net/minecraft/tags/TagKey", -1, shared), LegacyVersion.V1_18_2, null, -1), "the file name against a class 1.18 added");
    }

    /** Pehkui ships mixins for many versions: no table has all ids, and the file name says for which one the jar is. */
    @Test
    void codeForSeveralVersionsGoesByTheFileName() throws IOException {
        List<String> ids = new java.util.ArrayList<>(context);
        ids.addAll(List.of(only1171, other1171, only1201, "func_1_a"));
        String[] mixed = ids.toArray(String[]::new);
        assertEquals(LegacyVersion.V1_20_1, better(jar("mod-3.8+1.20.1-forge.jar", null, mixed), LegacyVersion.V1_17_1, null, 28));
        assertNull(better(jar("mod-3.8+1.20.1-again.jar", null, mixed), LegacyVersion.V1_17_1, "[1.17,)", 28), "a declared range");
        assertNull(better(jar("mod-3.8.jar", null, mixed), LegacyVersion.V1_17_1, null, 28));
    }

    @Test
    void aDeclaredLaterVersionAndASwitchedOffOneStayOut() throws IOException {
        String[] of1182 = {shared, upTo1182, in1182Only};
        assertNull(better(jar("a.jar", null, only1171, other1171), LegacyVersion.V1_20_1, "[1.19.3]", 44));
        assertNull(better(jar("b.jar", null, only1171, other1171), LegacyVersion.V1_20_1, "[1.19.4,1.20)", 43));
        String old = LoaderFlags.MC1182.get();
        LoaderFlags.MC1182.set("false");
        try {
            assertNull(better(jar("c.jar", null, of1182), LegacyVersion.V1_20_1, "[1.18.2,1.19)", 40));
        } finally {
            if (old == null) LoaderFlags.MC1182.clear();
            else LoaderFlags.MC1182.set(old);
        }
    }

    /** One id only another version has, in a jar large enough for one to count, against what the jar says of itself. */
    @Test
    void oneStrayIdDoesNotOutweighTheJarsOwnSigns() throws IOException {
        List<String> ids = new java.util.ArrayList<>(context);
        ids.add(upTo1182);
        String[] stray = ids.toArray(String[]::new);
        String graphics = "net/minecraft/client/gui/GuiGraphics";
        assertEquals(LegacyVersion.V1_18_2, better(jar("plain.jar", null, graphics, 9, stray), LegacyVersion.V1_20_1, null, 40), "the class alone does not hold it");
        assertNull(better(jar("mod-1.20.1-1.0.jar", null, graphics, 15, stray), LegacyVersion.V1_20_1, null, 47), "file name, class and Forge 47");
        assertNull(better(jar("mod-1.20.1-2.0.jar", null, graphics, 15, stray), LegacyVersion.V1_20_1, null, -1), "the file name");
        assertNull(better(jar("mod.jar", null, graphics, 15, stray), LegacyVersion.V1_20_1, null, 47), "Forge 47");
        ids.set(ids.size() - 1, only1201);
        assertNull(better(jar("mod-1.19.2-1.0.jar", null, ids.toArray(String[]::new)), LegacyVersion.V1_19_2, null, 43), "the file name of the chosen version");
        ids.add(other1201);
        assertEquals(LegacyVersion.V1_20_1, better(jar("mod-1.19.2-2.0.jar", null, ids.toArray(String[]::new)), LegacyVersion.V1_19_2, null, 43), "two ids do");
    }

    @Test
    void aForgeBoundAloneRulesOlderVersionsOut() throws IOException {
        for (int forge : new int[] {44, 45}) assertNull(better(jar("later" + forge + ".jar", null, only1171, other1171), LegacyVersion.V1_20_1, null, forge));
        assertEquals(LegacyVersion.V1_17_1, better(jar("fits.jar", null, only1171, other1171), LegacyVersion.V1_20_1, null, 37));
    }

    /** {@code versionRange="1.19.2"} is a wish in Maven's syntax (Forge loaded such a jar on any version), {@code [1.19.2]} a pin. */
    @Test
    void aVersionWithoutBracketsIsNoPin() throws IOException {
        for (Object[] c : new Object[][] {{LegacyVersion.V1_19_2, "1.19.2"}, {LegacyVersion.V1_18_2, "1.18.2"}, {LegacyVersion.V1_17_1, "1.17.1"}}) {
            LegacyVersion chosen = (LegacyVersion) c[0];
            for (int forge : new int[] {-1, 47}) {
                assertEquals(LegacyVersion.V1_20_1, better(jar("left.jar", null, only1201, other1201), chosen, (String) c[1], forge), c[1] + " " + forge);
                assertNull(better(jar("left.jar", null, only1201, other1201), chosen, "[" + c[1] + "]", forge), "pinned " + c[1] + " " + forge);
            }
        }
        assertNull(better(jar("a.jar", null, only1171, other1171), LegacyVersion.V1_19_2, "1.19.2", 43), "Forge 43 refuses a jar on 1.17.1");
        assertEquals(LegacyVersion.V1_20_1, better(jar("b.jar", null, only1201, other1201), LegacyVersion.V1_18_2, "1.18, 1.18.1,1.18.2", 40));
        assertEquals(LegacyVersion.V1_20_1, better(jar("c.jar", null, only1201, other1201), LegacyVersion.V1_17_1, "1.17", 37));
        assertEquals(LegacyVersion.V1_20_1, better(jar("d.jar", null, only1201, other1201), LegacyVersion.V1_19_2, "1.1", -1), "none of these versions");
        String old = LoaderFlags.MC1182.get();
        LoaderFlags.MC1182.set("false");
        try {
            assertNull(better(jar("e.jar", null, shared, upTo1182), LegacyVersion.V1_20_1, "1.18.2", 40), "switched off: not hosted as another version");
        } finally {
            if (old == null) LoaderFlags.MC1182.clear();
            else LoaderFlags.MC1182.set(old);
        }
    }

    /** Forge 47 refused a jar on 1.19.2 and older whatever the Minecraft range allows: a stray older id, or two, does not make it one. */
    @Test
    void aForgeBoundRulesAVersionOutWithARangeToo() throws IOException {
        String[] many = java.util.stream.Stream.concat(context.stream(), java.util.stream.Stream.of(only1192)).toArray(String[]::new);
        for (String range : new String[] {"[1.19.2,)", "[1.18,)", "[1.17.1,1.21)"}) {
            assertNull(better(jar("one.jar", null, many), LegacyVersion.V1_20_1, range, 47), range);
            assertNull(better(jar("two.jar", null, only1192, other1192), LegacyVersion.V1_20_1, range, 47), range);
            assertEquals(LegacyVersion.V1_19_2, better(jar("two.jar", null, only1192, other1192), LegacyVersion.V1_20_1, range, 43), range);
        }
    }

    /** Forge 47 also rules out the version a left-over "1.19.2" chose: with one id it lacks, or none; not for a jar of 1.19.4, which no version here is. */
    @Test
    void aForgeBoundRulesTheChosenVersionOut() throws IOException {
        String[] many = java.util.stream.Stream.concat(context.stream(), java.util.stream.Stream.of(only1201)).toArray(String[]::new), same = context.toArray(String[]::new);
        assertEquals(LegacyVersion.V1_20_1, better(jar("one.jar", null, many), LegacyVersion.V1_19_2, "1.19.2", 47));
        assertEquals(LegacyVersion.V1_20_1, better(jar("mymod-1.20.1.jar", null, same), LegacyVersion.V1_19_2, "1.19.2", 47));
        assertEquals(LegacyVersion.V1_20_1, better(jar("mymod.jar", null, same), LegacyVersion.V1_19_2, "1.19.2", 47));
        assertNull(better(jar("one.jar", null, many), LegacyVersion.V1_19_2, "1.19.2", 43), "one id does not outweigh the version it names");
        assertNull(better(jar("mymod.jar", null, same), LegacyVersion.V1_19_2, "1.19.2", 43));
        assertNull(better(jar("mymod.jar", null, same), LegacyVersion.V1_19_2, "[1.19.4]", 45));
    }

    /** Ids of 1.20.1 answer for a jar whose metadata alone says nothing or another version. */
    @Test
    void aJarOf1201WithLeftOverMetadataIsTaken() throws IOException {
        String range = "[[dependencies.example]]\nmodId=\"minecraft\"\nmandatory=true\nversionRange=\"[1.16.5]\"\nordering=\"NONE\"\nside=\"BOTH\"\n";
        String toml = "modLoader=\"javafml\"\nloaderVersion=\"%s\"\nlicense=\"x\"\n[[mods]]\nmodId=\"example\"\nversion=\"1\"\n";
        for (Path p : List.of(jar("left.jar", toml.formatted("[36,)") + range, shared, only1201, other1201), jar("1.17.1/any.jar", toml.formatted("*"), shared, only1201, other1201))) {
            LegacyJar j = LegacyJarInspector.inspect(p);
            assertNotNull(j, p.toString());
            assertNull(j.sourceVersion);
            assertEquals(LegacyVersion.V1_20_1, j.version);
        }
    }
}
