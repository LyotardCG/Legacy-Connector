package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.Notch125To147;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A jar that declares Minecraft 1.3.2 and has too few obfuscated references to count: the declaration decides, unless the jar names the game's classes and members the way only
 * mods of a later version do (an mcmod.info nobody updated). The evidence tests need the 1.3.2 name table ({@code -PtestTables} or {@code -Pmappings125}), else they are skipped.
 */
class Mc132DeclaredVersionTest {
    private static final String[] OBFUSCATED = {"a", "a", "()V"};

    @Test
    void theNamesOfALaterVersionProveIt(@TempDir Path dir) throws IOException {
        assertTrue(proves(dir, packaged("1.5.2", Mc132Jars.MIN_REFS)));
        assertTrue(proves(dir, packaged("1.6.4", Mc132Jars.MIN_REFS)));
    }

    @Test
    void aFewSuchNamesProveNothing(@TempDir Path dir) throws IOException {
        assertFalse(proves(dir, packaged("1.5.2", Mc132Jars.MIN_REFS - 1)));
    }

    @Test
    void namesThatNoTableHasProveNothing(@TempDir Path dir) throws IOException {
        List<String[]> calls = packaged("1.5.2", Mc132Jars.MIN_REFS);
        for (int i = 0; i < 2 * Mc132Jars.MIN_REFS; i++) calls.add(new String[] {"net/minecraft/item/ItemStack", "func_99999" + i + "_a", "()V"});
        assertFalse(proves(dir, calls));
    }

    @Test
    void theNamesOf132ProveNothing(@TempDir Path dir) throws IOException {
        List<String[]> calls = new ArrayList<>();
        for (String[] c : packaged("1.5.2", Mc132Jars.MIN_REFS)) {
            calls.add(OBFUSCATED);
            calls.add(new String[] {"net/minecraft/src/" + c[0].substring(c[0].lastIndexOf('/') + 1), c[1], c[2]}); // flat, as in 1.3.2 and 1.4.7
            calls.add(new String[] {"net/minecraft/server/MinecraftServer", c[1], c[2]}); // never obfuscated
        }
        assertFalse(proves(dir, calls));
    }

    @Test
    void anOutdatedDeclarationLosesToTheNames(@TempDir Path dir) throws IOException {
        assumeTrue(Notch125To147.available(LegacyVersion.V1_3_2), "no 1.3.2 table in this build");
        assertNull(evidence(jar(dir, packaged("1.5.2", 40))));
    }

    @Test
    void aDeclared132JarWithFewReferencesStays132(@TempDir Path dir) throws IOException {
        assumeTrue(Notch125To147.available(LegacyVersion.V1_3_2), "no 1.3.2 table in this build");
        String ev = evidence(jar(dir, List.of(OBFUSCATED, OBFUSCATED)));
        assertNotNull(ev);
        assertTrue(ev.startsWith("declares Minecraft 1.3"), ev);
    }

    private static boolean proves(Path dir, List<String[]> calls) throws IOException {
        try (ZipFile zip = new ZipFile(jar(dir, calls).toFile())) {
            return Mc132Jars.namesOfLaterVersion(zip);
        }
    }

    private static String evidence(Path file) throws IOException {
        JsonObject info = new JsonObject();
        info.addProperty("mcversion", "1.3.2");
        try (ZipFile zip = new ZipFile(file.toFile())) {
            return Mc132Jars.evidence(zip, new LegacyJar(file), List.of(), file, Map.of("testmod", info), () -> LegacyJarInspector.NotchFingerprint.scores(zip));
        }
    }

    /** {@code {owner, name, descriptor}} of members the version's table names, with the class's packaged name and the SRG id. */
    private static List<String[]> packaged(String version, int count) throws IOException {
        Map<String, String> classes = new HashMap<>();
        List<String[]> found = new ArrayList<>();
        try (InputStream in = Mc132DeclaredVersionTest.class.getClassLoader().getResourceAsStream("legacyconnector/legacy/" + version + "/notch.txt")) {
            assertNotNull(in);
            String[] lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n");
            for (String line : lines) {
                String[] p = line.split(" ");
                if (p[0].equals("C") && !p[1].equals(p[2])) classes.put(p[1], p[2]);
            }
            for (String line : lines) {
                String[] p = line.split(" ");
                if (found.size() < count && p[0].equals("M") && classes.containsKey(p[1]) && p[4].startsWith("func_")) found.add(new String[] {classes.get(p[1]), p[4], "()V"});
            }
        }
        assertEquals(count, found.size());
        return found;
    }

    private static Path jar(Path dir, List<String[]> calls) throws IOException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "testmod/Main", null, "java/lang/Object", null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "load", "()V", null, null);
        m.visitCode();
        for (String[] c : calls) m.visitMethodInsn(Opcodes.INVOKESTATIC, c[0], c[1], c[2], false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        Path file = Files.createTempFile(dir, "mod", ".jar");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(file))) {
            out.putNextEntry(new ZipEntry("testmod/Main.class"));
            out.write(cw.toByteArray());
            out.closeEntry();
        }
        return file;
    }
}
