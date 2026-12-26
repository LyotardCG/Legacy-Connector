package org.kylebeep.legacyconnector.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Detection of Minecraft 1.1 and 1.0.0 ModLoader jars on tiny synthetic jars: told apart from each other and from 1.2.5, reported when switched off. */
class McEarlyJarsTest {
    private static Set<String> table(String resource) throws IOException {
        return table(resource, "c");
    }

    private static Set<String> table(String resource, String side) throws IOException {
        Set<String> out = new HashSet<>();
        try (InputStream raw = McEarlyJarsTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(raw, resource);
            BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(raw), StandardCharsets.UTF_8));
            for (String l = r.readLine(); l != null; l = r.readLine()) {
                String[] p = l.split("\t");
                if (p.length == 5 && p[0].equals(side) && p[1].equals("M") && p[2].indexOf('/') < 0) out.add(p[2] + "\t" + p[3] + "\t" + p[4]);
            }
        }
        return out;
    }

    /** Methods of {@code own} that none of the {@code others} has: a jar calling them can only be of that release. */
    private static List<String[]> onlyIn(String own, String... others) throws IOException {
        Set<String> mine = table(own);
        for (String o : others) mine.removeAll(table(o));
        List<String[]> out = new ArrayList<>();
        for (String m : mine) out.add(m.split("\t"));
        out.sort((a, b) -> String.join("", a).compareTo(String.join("", b)));
        return out;
    }

    static Path modJar(Path dir, String file, List<String[]> calls) throws IOException {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod_Test", null, "BaseMod", null);
        MethodVisitor init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "BaseMod", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor load = cw.visitMethod(Opcodes.ACC_PUBLIC, "load", "()V", null, null);
        load.visitCode();
        for (String[] c : calls) load.visitMethodInsn(Opcodes.INVOKESTATIC, c[0], c[1], c[2], false);
        load.visitInsn(Opcodes.RETURN);
        load.visitMaxs(0, 0);
        load.visitEnd();
        cw.visitEnd();
        Path jar = dir.resolve(file);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("mod_Test.class"));
            z.write(cw.toByteArray());
            z.closeEntry();
        }
        return jar;
    }

    @Test
    void releaseOnlyMembersTellTheReleasesApart(@TempDir Path dir) throws IOException {
        List<String[]> only11 = onlyIn("legacyconnector/detect/notch-1.1.txt.gz", "legacyconnector/detect/notch-1.0.0.txt.gz", Mc125Jars.RESOURCE);
        List<String[]> only10 = onlyIn("legacyconnector/detect/notch-1.0.0.txt.gz", "legacyconnector/detect/notch-1.1.txt.gz", Mc125Jars.RESOURCE);
        assertTrue(only11.size() >= 40 && only10.size() >= 40, "the releases have members of their own: " + only11.size() + " / " + only10.size());
        try (ZipFile z = new ZipFile(modJar(dir, "a.jar", only11.subList(0, 40)).toFile())) {
            McEarlyJars.Found f = McEarlyJars.detect(z, () -> null);
            assertNotNull(f, "a jar that calls 1.1-only members is 1.1");
            assertEquals(McEarlyJars.Era.V1_1, f.era());
        }
        try (ZipFile z = new ZipFile(modJar(dir, "b.jar", only10.subList(0, 40)).toFile())) {
            McEarlyJars.Found f = McEarlyJars.detect(z, () -> null);
            assertNotNull(f, "a jar that calls 1.0-only members is 1.0");
            assertEquals(McEarlyJars.Era.V1_0, f.era());
        }
    }

    /**
     * The server of 1.0 is 1.0.1 (re-released with another obfuscation at once), and every server build of a 1.0 mod uses its names.
     */
    @Test
    void aServerBuildOf10IsRecognisedOnTheServerSide(@TempDir Path dir) throws IOException {
        Set<String> server = table("legacyconnector/detect/notch-1.0.0.txt.gz", "s");
        for (String o : new String[] {"legacyconnector/detect/notch-1.0.0.txt.gz", "legacyconnector/detect/notch-1.1.txt.gz", Mc125Jars.RESOURCE}) server.removeAll(table(o, "c"));
        for (String o : new String[] {"legacyconnector/detect/notch-1.1.txt.gz", Mc125Jars.RESOURCE}) server.removeAll(table(o, "s"));
        List<String[]> calls = new ArrayList<>();
        server.stream().sorted().limit(40).forEach(m -> calls.add(m.split("\t")));
        assertEquals(40, calls.size());
        try (ZipFile z = new ZipFile(modJar(dir, "s.jar", calls).toFile())) {
            McEarlyJars.Found f = McEarlyJars.detect(z, () -> null);
            assertNotNull(f);
            assertEquals(McEarlyJars.Era.V1_0, f.era());
            assertEquals('s', f.side());
        }
    }

    @Test
    void aMinecraft125JarIsNotTakenForAnEarlyRelease(@TempDir Path dir) throws IOException {
        List<String[]> only125 = onlyIn(Mc125Jars.RESOURCE, "legacyconnector/detect/notch-1.1.txt.gz", "legacyconnector/detect/notch-1.0.0.txt.gz");
        assertTrue(only125.size() >= 40);
        try (ZipFile z = new ZipFile(modJar(dir, "c.jar", only125.subList(0, 40)).toFile())) {
            assertNull(McEarlyJars.detect(z, () -> null));
        }
    }

    @Test
    void switchedOffIsReportedNeverHosted(@TempDir Path dir) throws IOException {
        List<String[]> only11 = onlyIn("legacyconnector/detect/notch-1.1.txt.gz", "legacyconnector/detect/notch-1.0.0.txt.gz", Mc125Jars.RESOURCE);
        LoaderFlags.MC11.set("false");
        try {
            Path jar = modJar(dir, "mod_Test.jar", only11.subList(0, 40));
            assertNull(LegacyJarInspector.inspect(jar), "not hosted");
            McEarlyJars.Unsupported u = McEarlyJars.takeUnsupported(jar);
            assertNotNull(u);
            assertEquals(McEarlyJars.Era.V1_1, u.era());
            String line = McEarlyJars.reportLine(u.era(), "a.jar", u.evidence());
            assertTrue(line.contains("support is switched off") && line.contains("versions.minecraft11=true") && line.endsWith(")"), line);
            assertNull(McEarlyJars.takeUnsupported(jar), "taken once");
        } finally {
            LoaderFlags.MC11.clear();
        }
    }

    /** Needs the real join table (run with {@code -Pmappings125}): the jar is a 1.4.7 jar whose source version is 1.1. */
    @Test
    void optedInJarIsHostedAs147(@TempDir Path dir) throws IOException {
        org.junit.jupiter.api.Assumptions.assumeTrue(org.kylebeep.legacyconnector.loader.transform.Notch125To147.available(LegacyVersion.V1_1), "needs -Pmappings125");
        List<String[]> only11 = onlyIn("legacyconnector/detect/notch-1.1.txt.gz", "legacyconnector/detect/notch-1.0.0.txt.gz", Mc125Jars.RESOURCE);
        LegacyJar jar = LegacyJarInspector.inspect(modJar(dir, "mod_Test.jar", only11.subList(0, 40)));
        assertNotNull(jar);
        assertEquals(LegacyVersion.V1_4_7, jar.version);
        assertEquals(LegacyVersion.V1_1, jar.sourceVersion);
        assertEquals('c', jar.notchSide);
    }
}
