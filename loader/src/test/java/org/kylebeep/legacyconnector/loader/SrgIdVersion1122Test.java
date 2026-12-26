package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Jars that declare no Minecraft version: 1.9.4 and 1.10.2 are told by the ids of the game members they use. The ids come from the name tables. */
class SrgIdVersion1122Test {
    @TempDir Path dir;

    @BeforeEach
    @AfterEach
    void reset() {
        System.clearProperty(Mc194Jars.PROPERTY);
        System.clearProperty(Mc1102Jars.PROPERTY);
        Mc194Jars.configure(new Properties());
        Mc1102Jars.configure(new Properties());
    }

    /** A method id the first version has and the others lack. */
    private static String only(LegacyVersion version, LegacyVersion... without) {
        Set<String> ids = new TreeSet<>(McpMappings.ids(version));
        for (LegacyVersion v : without) ids.removeAll(McpMappings.ids(v));
        return ids.stream().filter(id -> id.startsWith("func_")).findFirst().orElseThrow();
    }

    private static final LegacyVersion V8 = LegacyVersion.V1_8_9, V9 = LegacyVersion.V1_9_4, V10 = LegacyVersion.V1_10_2, V11 = LegacyVersion.V1_11_2, V12 = LegacyVersion.V1_12_2;

    private static String shared() {
        Set<String> ids = new TreeSet<>(McpMappings.ids(V9));
        for (LegacyVersion v : new LegacyVersion[] {V10, V11, V12}) ids.retainAll(McpMappings.ids(v));
        ids.removeAll(McpMappings.ids(V8));
        return ids.stream().filter(id -> id.startsWith("func_")).findFirst().orElseThrow();
    }

    private Path jar(String folder, String accepted, String mcversion, String inString, String... calls) throws Exception {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "testmod/Main", null, "java/lang/Object", null);
        var mod = cw.visitAnnotation("Lnet/minecraftforge/fml/common/Mod;", true);
        mod.visit("modid", "testmod");
        if (accepted != null) mod.visit("acceptedMinecraftVersions", accepted);
        mod.visitEnd();
        var m = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "()V", null, null);
        m.visitCode();
        for (String call : calls) m.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/item/Item", call, "()V", false);
        if (inString != null) {
            m.visitLdcInsn(inString);
            m.visitInsn(Opcodes.POP);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "testmod/Other", inString, "()V", false);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        Path at = Files.createDirectories(dir.resolve(folder)).resolve("testmod.jar");
        try (var zip = new ZipOutputStream(Files.newOutputStream(at))) {
            zip.putNextEntry(new ZipEntry("testmod/Main.class"));
            zip.write(cw.toByteArray());
            if (mcversion != null) {
                zip.putNextEntry(new ZipEntry("mcmod.info"));
                zip.write(("[{\"modid\":\"testmod\",\"mcversion\":\"" + mcversion + "\"}]").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        return at;
    }

    private static LegacyVersion source(Path jar) throws Exception {
        LegacyJar read = LegacyJarInspector.inspect(jar);
        assertEquals(V12, read.version);
        return read.sourceVersion;
    }

    @Test
    void theIdsTellTheVersion() throws Exception {
        assertEquals(V9, source(jar("mods", null, null, null, shared(), only(V9, V10, V11, V12))));
        assertEquals(V9, source(jar("mods", null, "${mcversion}", null, shared(), only(V9, V10, V11, V12))), "a placeholder says nothing");
        assertEquals(V10, source(jar("mods", null, null, null, shared(), only(V10, V11, V12))));
        assertNull(source(jar("mods", null, null, null, shared())));
    }

    @Test
    void aDeclarationWins() throws Exception {
        String gone = only(V9, V10, V11, V12);
        assertNull(source(jar("mods", "[1.12.2]", null, null, shared(), gone)));
        assertNull(source(jar("mods", null, "1.12.2", null, shared(), gone)));
        assertNull(source(jar("1.12.2", null, null, null, shared(), gone)));
        assertEquals(V11, source(jar("1.11.2", null, null, null, shared(), gone)));
    }

    @Test
    void aLaterIdLeavesTheJarToTheLaterVersion() throws Exception {
        assertNull(source(jar("mods", null, null, null, shared(), only(V9, V10, V11, V12), only(V12, V11, V10, V9, V8))));
    }

    @Test
    void aNameInAStringOrOfAnotherClassIsNoUse() throws Exception {
        assertNull(source(jar("mods", null, null, only(V9, V10, V11, V12), shared())));
    }

    @Test
    void olderJarsAndSwitchedOffVersionsAreNotClaimed() throws Exception {
        Set<String> both = new HashSet<>(McpMappings.ids(V8));
        both.retainAll(McpMappings.ids(V9));
        for (LegacyVersion v : new LegacyVersion[] {V10, V11, V12}) both.removeAll(McpMappings.ids(v));
        assertFalse(both.isEmpty());
        assertNull(SrgIdVersion1122.decide(both));
        System.setProperty(Mc194Jars.PROPERTY, "false");
        assertNull(source(jar("mods", null, null, null, shared(), only(V9, V10, V11, V12))));
    }
}
