package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.ForwardStage;

/** Recognition of Forge 1.14.4 jars ({@link Mc1144Jars}): source version 1.14.4, hosted as 1.20.1 after forward stage Z0 and the stages after it. */
class Mc1144JarsTest {
    @TempDir
    Path dir;

    @AfterEach
    void clearSwitch() {
        System.clearProperty(LoaderFlags.MC1144.property());
    }

    private static String toml(String forgeRange, String mcRange) {
        StringBuilder sb = new StringBuilder();
        sb.append("modLoader=\"javafml\"\nloaderVersion=\"[28,)\"\n");
        sb.append("license=\"MIT\"\n[[mods]]\nmodId=\"examplemod\"\nversion=\"1.0\"\ndisplayName=\"Example\"\n");
        if (forgeRange != null) sb.append("[[dependencies.examplemod]]\nmodId=\"forge\"\nmandatory=true\nversionRange=\"").append(forgeRange).append("\"\n");
        if (mcRange != null) sb.append("[[dependencies.examplemod]]\nmodId=\"minecraft\"\nmandatory=true\nversionRange=\"").append(mcRange).append("\"\n");
        return sb.toString();
    }

    private Path jar(String name, String toml, String classRef) throws IOException {
        Path p = dir.resolve(name);
        Files.createDirectories(p.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            out.write(toml.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            out.putNextEntry(new ZipEntry("example/Example.class"));
            out.write(exampleClass(classRef == null ? "net/minecraft/item/Item" : classRef));
            out.closeEntry();
        }
        return p;
    }

    /** A class that references {@code classRef} as a class entry ({@code new}). */
    private static byte[] exampleClass(String classRef) {
        org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
        cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "example/Example", null, "java/lang/Object", null);
        org.objectweb.asm.MethodVisitor mv = cw.visitMethod(org.objectweb.asm.Opcodes.ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        mv.visitCode();
        mv.visitTypeInsn(org.objectweb.asm.Opcodes.NEW, classRef);
        mv.visitInsn(org.objectweb.asm.Opcodes.ARETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static LegacyJar inspect(Path p) throws IOException {
        try (ZipFile zip = new ZipFile(p.toFile())) {
            return LegacyJarInspector.inspectForge1201(zip, p);
        }
    }

    private static LegacyVersion source(LegacyJar j) {
        return j == null ? null : j.sourceVersion;
    }

    @Test
    void minecraftRangeOf114IsA1144Jar() throws IOException {
        for (String range : new String[] {"[1.14.4]", "[1.14,1.15)", "[1.14.4,1.15)"}) {
            LegacyJar j = inspect(jar("r" + range.length() + ".jar", toml("[28,)", range), null));
            assertNotNull(j, range);
            assertEquals(LegacyVersion.V1_20_1, j.version, range);
            assertEquals(LegacyVersion.V1_14_4, j.sourceVersion, range);
            assertTrue(j.versionEvidence.contains("mods.toml depends on minecraft " + range), j.versionEvidence);
        }
        assertEquals("1.14.4", ForwardStage.chainFrom("1.14.4").get(0).source());
        assertEquals("1.15.2", ForwardStage.chainFrom("1.14.4").get(1).source());
    }

    @Test
    void a114OnlyClassIsA1144Jar() throws IOException {
        // no minecraft range, a lax Forge range: the 1.14 block render layer decides
        LegacyJar j = inspect(jar("c.jar", toml("[28,)", null), "net/minecraft/util/BlockRenderLayer"));
        assertEquals(LegacyVersion.V1_14_4, source(j));
        assertTrue(j.versionEvidence.contains("net.minecraft.util.BlockRenderLayer"), j.versionEvidence);
        // an open range that names 1.14 and newer falls through to the class evidence
        assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("o.jar", toml("[28,)", "[1.14.4,)"), "net/minecraft/world/IEnviromentBlockReader"))));
        assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("e.jar", toml("[24,)", "[1.14,)"), "net/minecraftforge/fml/client/event/ConfigChangedEvent"))));
    }

    /** Names of Forge 28 that Forge 31 gave up: hosted as 1.15.2 such a jar kept them unresolved (overlay, config reload, player events). */
    @Test
    void forge28OnlyNamesMakeA1144Jar() throws IOException {
        for (String name : new String[] {"net/minecraftforge/client/ForgeIngameGui", "net/minecraftforge/fml/config/ModConfig$ConfigReloading"})
            assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("f" + name.length() + ".jar", toml("[28,)", null), name))), name);
        String desc = "()Lnet/minecraft/entity/player/PlayerEntity;";
        assertNotNull(Mc1152Jars.srgMember(call("net/minecraftforge/event/entity/player/PlayerInteractEvent$RightClickBlock", "getEntityPlayer", desc), Mc1144Jars.FORGE_ONLY_114));
        assertEquals(null, Mc1152Jars.srgMember(call("example/Own", "getEntityPlayer", desc), Mc1144Jars.FORGE_ONLY_114));
    }

    @Test
    void theFolderMakesA1144Jar() throws IOException {
        assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("mods/1.14.4/f.jar", toml(null, null), null))));
        assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("mods/1.14.4/g.jar", toml("[28,)", null), null))));
    }

    @Test
    void aLaxForgeRangeAloneIsNot114() throws IOException {
        // [28,) is a lower bound 1.15 and 1.16 builds carry too: without a 1.14 range, class or folder it decides nothing
        assertNotEquals(LegacyVersion.V1_14_4, source(inspect(jar("l.jar", toml("[28,)", null), null))));
        // a 1.16 build with the lax range and a 1.16-only class
        assertNotEquals(LegacyVersion.V1_14_4, source(inspect(jar("s.jar", toml("[28,)", null), "net/minecraft/block/AbstractBlock"))));
    }

    @Test
    void aWideRangeWith114ClassesIs114() throws IOException {
        // Mc1152Jars reads 1.15's "before 1.16" markers for a range that holds later versions too; Mc1144Jars is asked first and keeps a 1.14 jar
        assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("wa.jar", toml("[28,)", "[1.14,)"), "net/minecraft/util/BlockRenderLayer"))));
        assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("wb.jar", toml("[28,)", "[1.14.4,1.16]"), "net/minecraft/client/renderer/entity/model/RendererModel"))));
    }

    @Test
    void a1152JarWithPre116MarkersIsNot114() throws IOException {
        // classes 1.14 and 1.15 share (removed in 1.16) prove nothing about 1.14: such a jar is left to Mc1152Jars
        assertNotEquals(LegacyVersion.V1_14_4, source(inspect(jar("p.jar", toml("[28,)", "[1.14,)"), "com/mojang/datafixers/Dynamic"))));
        assertNotEquals(LegacyVersion.V1_14_4, source(inspect(jar("q.jar", toml("[31,)", "[1.15,)"), "net/minecraft/client/renderer/Vector3f"))));
    }

    @Test
    void aJarWithoutARangeThatCallsA114MethodIs114() throws IOException {
        // Vec3d is shared with 1.15 (Mc1152Jars' marker); isSneaking's 1.14 id is not
        assertEquals(LegacyVersion.V1_14_4, source(inspect(callJar("m.jar", "func_70093_af"))));
        assertEquals(LegacyVersion.V1_15_2, source(inspect(callJar("n.jar", "func_225608_bj_"))));
    }

    @Test
    void theMethodIdsOnlyExistIn114() throws IOException {
        for (String id : Mc1144Jars.SRG_ONLY_114) {
            assertTrue(srgIds("1.14.4").contains(id), id + " is no 1.14.4 id");
            for (String later : new String[] {"1.15.2", "1.16.5"}) assertTrue(!srgIds(later).contains(id), id + " also exists in " + later);
        }
    }

    /** {@code sendMessage(text)} kept its id when 1.16 gave it a sender: only the old shape says "before 1.16". */
    @Test
    void theOldChatCallIsNo116Jar() {
        String old = "(Lnet/minecraft/util/text/ITextComponent;)V", with = "(Lnet/minecraft/util/text/ITextComponent;Ljava/util/UUID;)V";
        assertEquals("func_145747_a", Mc1152Jars.srgMember(chatCall(old), Mc1152Jars.SRG_ONLY_115));
        assertEquals(null, Mc1152Jars.srgMember(chatCall(with), Mc1152Jars.SRG_ONLY_115));
    }

    private static byte[] chatCall(String desc) {
        return call("net/minecraft/entity/Entity", "func_145747_a", desc);
    }

    private static byte[] call(String owner, String name, String desc) {
        org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
        cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_ABSTRACT, "example/Chat", null, "java/lang/Object", null);
        cw.newMethod(owner, name, desc, false);
        cw.visitEnd();
        return cw.toByteArray();
    }

    private final java.util.Map<String, java.util.Set<String>> idsByVersion = new java.util.HashMap<>();

    private java.util.Set<String> srgIds(String version) throws IOException {
        java.util.Set<String> known = idsByVersion.get(version);
        if (known != null) return known;
        java.util.Set<String> out = new java.util.HashSet<>();
        try (java.io.InputStream in = Mc1144Jars.class.getClassLoader().getResourceAsStream("legacyconnector/mappings/" + version + "/srg-mojang.tsv")) {
            assertNotNull(in, "no name table for " + version);
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) out.add(line.split("[\t@]", 2)[0]);
        }
        idsByVersion.put(version, out);
        return out;
    }

    /** A jar without a minecraft range whose class makes a {@code Vec3d} and calls {@code Entity.<id>()}. */
    private Path callJar(String name, String id) throws IOException {
        org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
        cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "example/Example", null, "java/lang/Object", null);
        org.objectweb.asm.MethodVisitor mv = cw.visitMethod(org.objectweb.asm.Opcodes.ACC_STATIC, "make", "(Lnet/minecraft/entity/Entity;)Ljava/lang/Object;", null, null);
        mv.visitCode();
        mv.visitVarInsn(org.objectweb.asm.Opcodes.ALOAD, 0);
        mv.visitMethodInsn(org.objectweb.asm.Opcodes.INVOKEVIRTUAL, "net/minecraft/entity/Entity", id, "()Z", false);
        mv.visitInsn(org.objectweb.asm.Opcodes.POP);
        mv.visitTypeInsn(org.objectweb.asm.Opcodes.NEW, "net/minecraft/util/math/Vec3d");
        mv.visitInsn(org.objectweb.asm.Opcodes.ARETURN);
        mv.visitMaxs(1, 1);
        mv.visitEnd();
        cw.visitEnd();
        Path p = dir.resolve(name);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            out.write(toml("[28,)", null).getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            out.putNextEntry(new ZipEntry("example/Example.class"));
            out.write(cw.toByteArray());
            out.closeEntry();
        }
        return p;
    }

    @Test
    void a1152JarIsNot114() throws IOException {
        assertNotEquals(LegacyVersion.V1_14_4, source(inspect(jar("v.jar", toml("[31,)", "[1.15.2,1.16)"), null))));
        assertNotEquals(LegacyVersion.V1_14_4, source(inspect(jar("w.jar", toml("[31,)", null), "net/minecraft/util/BlockRenderLayer"))));
    }

    @Test
    void switchedOffHandsTheJarOn() throws IOException {
        System.setProperty(LoaderFlags.MC1144.property(), "false");
        assertNotEquals(LegacyVersion.V1_14_4, source(inspect(jar("x.jar", toml("[28,)", "[1.14.4]"), "net/minecraft/util/BlockRenderLayer"))));
    }

    /** A mod ported to 1.15 whose mods.toml still says 1.14: the methods it calls tell; 1.14 ids leave it a 1.14 jar. */
    @Test
    void aLeftOver114RangeOnA115Build() throws IOException {
        // ids as class entries: the scan reads the class file's names
        for (String range : new String[] {"[1.14.4]", "[1.14]"}) {
            assertEquals(LegacyVersion.V1_15_2, source(inspect(jar("ported" + range.length() + ".jar", toml("[28,)", range), "example/func_225533_a_"))), range);
            assertEquals(LegacyVersion.V1_14_4, source(inspect(jar("own" + range.length() + ".jar", toml("[28,)", range), "example/func_225499_a_"))), range);
        }
    }
}
