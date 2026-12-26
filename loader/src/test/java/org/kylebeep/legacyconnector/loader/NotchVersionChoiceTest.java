package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.mapping.NotchNames;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * An FML jar with obfuscated names is the version its references fit. {@code @PreInit} counts as a 1.6.4 marker but exists in 1.5.x too: it and the file name
 * decide only when the references do not.
 */
class NotchVersionChoiceTest {
    @Test
    void aMarkerDoesNotOutweighTheReferences(@TempDir Path dir) throws IOException {
        LegacyJar jar = inspect(dir, "Mod_MC1.5.1.zip", "1.5.2", 20);
        assertEquals(LegacyVersion.V1_5_2, jar.version, jar.versionEvidence);
        assertTrue(jar.versionEvidence.contains("obfuscated names match Minecraft 1.5.2"), jar.versionEvidence);
    }

    @Test
    void aMarkerThatAgreesWithTheReferencesKeepsItsVersion(@TempDir Path dir) throws IOException {
        assertEquals(LegacyVersion.V1_6_4, inspect(dir, "Mod.zip", "1.6.4", 20).version);
    }

    @Test
    void theFileNameDoesNotOutweighTheReferences(@TempDir Path dir) throws IOException {
        assertEquals(LegacyVersion.V1_6_4, inspect(dir, "Mod-1.5.2.zip", "1.6.4", 20).version);
    }

    @Test
    void theReferencesOf147StillComeFirst(@TempDir Path dir) throws IOException {
        assertEquals(LegacyVersion.V1_4_7, inspect(dir, "Mod-1.5.2.zip", "1.4.7", 20).version);
    }

    @Test
    void withTooFewReferencesTheMarkerAndTheFileNameDecide(@TempDir Path dir) throws IOException {
        assertEquals(LegacyVersion.V1_6_4, inspect(dir, "Mod.zip", "1.5.2", 5).version, "the marker");
        assertEquals(LegacyVersion.V1_5_2, inspect(dir, "Mod-1.5.2.zip", "1.6.4", 5).version, "the file name");
    }

    @Test
    void aClearMatchNeedsShareAndLead() {
        assertEquals(1, LegacyJarInspector.clearMatch(new double[] {0.09, 0.86, 0.23}));
        assertEquals(2, LegacyJarInspector.clearMatch(new double[] {0.1, 0.2, 0.6}));
        assertEquals(-1, LegacyJarInspector.clearMatch(new double[] {0.1, 0.59, 0.2}), "share too small");
        assertEquals(-1, LegacyJarInspector.clearMatch(new double[] {0.1, 0.9, 0.8}), "lead too small");
        assertEquals(-1, LegacyJarInspector.clearMatch(null));
    }

    private static LegacyJar inspect(Path dir, String name, String namesOf, int refs) throws IOException {
        Path file = dir.resolve(name);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(file))) {
            out.putNextEntry(new ZipEntry("testmod/Main.class"));
            out.write(modClass(membersOnlyIn(namesOf, refs)));
            out.closeEntry();
        }
        LegacyJar jar = LegacyJarInspector.inspect(file);
        assertNotNull(jar);
        return jar;
    }

    /** {@code {owner, name, descriptor}} of static-shaped calls whose obfuscated names exist in one version's table and in neither of the others. */
    private static List<String[]> membersOnlyIn(String version, int count) throws IOException {
        List<String[]> found = new ArrayList<>();
        try (InputStream in = NotchNames.class.getClassLoader().getResourceAsStream("legacyconnector/legacy/" + version + "/notch.txt")) {
            assertNotNull(in);
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] p = line.trim().split(" ");
                if (!p[0].equals("M") || p[1].indexOf('/') >= 0 || p[2].length() > 3 || p[2].startsWith("<") || !p[3].startsWith("()")) continue;
                boolean elsewhere = false;
                for (String other : List.of("1.4.7", "1.5.2", "1.6.4")) {
                    if (!other.equals(version)) elsewhere |= NotchNames.get(other).method(p[1], p[2], p[3], null) != null;
                }
                if (!elsewhere) found.add(new String[] {p[1], p[2], p[3]});
                if (found.size() == count) break;
            }
        }
        assertEquals(count, found.size());
        return found;
    }

    private static byte[] modClass(List<String[]> calls) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "testmod/Main", null, "java/lang/Object", null);
        var mod = cw.visitAnnotation("Lcpw/mods/fml/common/Mod;", true);
        mod.visit("modid", "TestMod");
        mod.visitEnd();
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "preInit", "(Lcpw/mods/fml/common/event/FMLPreInitializationEvent;)V", null, null);
        m.visitAnnotation("Lcpw/mods/fml/common/Mod$PreInit;", true).visitEnd();
        m.visitCode();
        for (String[] c : calls) {
            m.visitMethodInsn(Opcodes.INVOKESTATIC, c[0], c[1], c[2], false);
            switch (c[2].charAt(c[2].indexOf(')') + 1)) {
                case 'V' -> {}
                case 'J', 'D' -> m.visitInsn(Opcodes.POP2);
                default -> m.visitInsn(Opcodes.POP);
            }
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }
}
