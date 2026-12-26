package org.kylebeep.legacyconnector.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.Notch125To147;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The four releases that are renamed to 1.4.7's obfuscation (1.0, 1.1, 1.2.5, 1.3.2) against each other through the whole {@link LegacyJarInspector}: a jar of one release is taken
 * as that release wherever it lies, and never as a neighbour. Needs the join tables ({@code -Pmappings125}).
 */
class NotchSourceRecognitionTest {
    private static final Map<LegacyVersion, String> FOLDERS = new LinkedHashMap<>(Map.of(LegacyVersion.V1_0, "1.0", LegacyVersion.V1_1, "1.1", LegacyVersion.V1_2_5, "1.2.5", LegacyVersion.V1_3_2, "1.3.2"));

    private static void assumeTables() {
        for (LegacyVersion v : FOLDERS.keySet()) assumeTrue(Notch125To147.available(v), "no " + v.id() + " name table in this build (-Pmappings125)");
    }

    /** The client methods of a release (owner, name, descriptor), from its join table. */
    private static Set<String> methods(LegacyVersion v) throws IOException {
        Set<String> out = new HashSet<>();
        try (InputStream in = getTable(v); BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String l = r.readLine(); l != null; l = r.readLine()) {
                String[] p = l.split("\t");
                if (p.length >= 8 && p[0].equals("M") && p[1].equals("c") && p[2].indexOf('/') < 0 && p[3].length() <= 3) out.add(p[2] + "\t" + p[3] + "\t" + p[4]);
            }
        }
        return out;
    }

    private static InputStream getTable(LegacyVersion v) {
        InputStream in = NotchSourceRecognitionTest.class.getClassLoader().getResourceAsStream("legacyconnector/mappings/" + v.id() + "/notch-to-147.tsv");
        assertNotNull(in, "table of " + v.id());
        return in;
    }

    @Test
    void eachReleaseIsRecognisedWhereverTheJarLies(@TempDir Path dir) throws IOException {
        assumeTables();
        for (LegacyVersion v : FOLDERS.keySet()) {
            Set<String> mine = methods(v);
            for (LegacyVersion o : FOLDERS.keySet()) if (o != v) mine.removeAll(methods(o));
            List<String> sorted = new ArrayList<>(mine);
            java.util.Collections.sort(sorted);
            assertTrue(sorted.size() >= 40, v.id() + " has methods of its own: " + sorted.size());
            // spread over the table, so the pick is not one class
            List<String[]> calls = new ArrayList<>();
            for (int i = 0; i < 40; i++) calls.add(sorted.get(i * sorted.size() / 40).split("\t"));
            // the root, the release's own folder, and mods/1.4.7 (where older builds sorted such jars)
            for (String folder : new String[] {"root", FOLDERS.get(v), "1.4.7"}) {
                Path target = Files.createDirectories(dir.resolve(v.id() + "-case").resolve(folder));
                LegacyJar jar = LegacyJarInspector.inspect(McEarlyJarsTest.modJar(target, "mod_Test.jar", calls));
                assertNotNull(jar, v.id() + " in " + folder + " is hosted");
                assertEquals(v, jar.sourceVersion, folder + ": " + jar.versionEvidence);
                assertEquals(LegacyVersion.V1_4_7, jar.version, folder);
            }
        }
    }

    /** A small 1.1 mod whose names mostly exist in 1.2.5 as well (36 of 40): the full fit wins, except in {@code mods/1.2.5/}, which only a clear lead overrules. */
    @Test
    void aFullFitWinsOverAPartialOneWithoutAWideMargin(@TempDir Path dir) throws IOException {
        assumeTables();
        Set<String> shared = methods(LegacyVersion.V1_1), own = methods(LegacyVersion.V1_1);
        shared.retainAll(methods(LegacyVersion.V1_2_5));
        own.removeAll(methods(LegacyVersion.V1_2_5));
        own.removeAll(methods(LegacyVersion.V1_0));
        List<String[]> calls = new ArrayList<>();
        shared.stream().sorted().limit(36).forEach(m -> calls.add(m.split("\t")));
        own.stream().sorted().limit(4).forEach(m -> calls.add(m.split("\t")));
        assertEquals(40, calls.size());
        LegacyJar root = LegacyJarInspector.inspect(McEarlyJarsTest.modJar(Files.createDirectories(dir.resolve("root")), "mod_Test.jar", calls));
        assertEquals(LegacyVersion.V1_1, root.sourceVersion, root.versionEvidence);
        LegacyJar sorted = LegacyJarInspector.inspect(McEarlyJarsTest.modJar(Files.createDirectories(dir.resolve("1.2.5")), "mod_Test.jar", calls));
        assertEquals(LegacyVersion.V1_2_5, sorted.sourceVersion, sorted.versionEvidence);
    }

    /** A version folder decides as long as the names leave a doubt: here 14 of 20 exist in 1.0 too, and 1.3.2 has all. */
    @Test
    void theFolderDecidesWhenTheNamesFitItsReleaseToo(@TempDir Path dir) throws IOException {
        assumeTables();
        LegacyJar jar = LegacyJarInspector.inspect(McEarlyJarsTest.modJar(Files.createDirectories(dir.resolve("1.0")), "mod_Test.jar", mixed(LegacyVersion.V1_3_2, LegacyVersion.V1_0, 14, 6)));
        assertNotNull(jar);
        assertEquals(LegacyVersion.V1_0, jar.sourceVersion, jar.versionEvidence);
    }

    /** A jar sorted into the wrong version folder: its names all exist in one release and hardly any in the folder's, so the folder would rename every class to a wrong one. */
    @Test
    void aJarInTheWrongFolderIsTakenByItsNames(@TempDir Path dir) throws IOException {
        assumeTables();
        LegacyVersion[][] cases = {{LegacyVersion.V1_3_2, LegacyVersion.V1_0}, {LegacyVersion.V1_2_5, LegacyVersion.V1_1}, {LegacyVersion.V1_0, LegacyVersion.V1_2_5}, {LegacyVersion.V1_1, LegacyVersion.V1_3_2}};
        for (LegacyVersion[] c : cases) {
            LegacyJar jar = LegacyJarInspector.inspect(McEarlyJarsTest.modJar(Files.createDirectories(dir.resolve(FOLDERS.get(c[1]))), "mod_Test.jar", mixed(c[0], c[1], 2, 35)));
            assertNotNull(jar, c[0] + " in the folder of " + c[1]);
            assertEquals(c[0], jar.sourceVersion, jar.versionEvidence);
        }
    }

    /** The modules of one Beta 1.7.3 mod filed under 1.0: all of them are Beta, also the one whose names exist in 1.0 by chance at more than 60%. */
    @Test
    void aBetaJarInAVersionFolderIsBeta(@TempDir Path dir) throws IOException {
        assumeTables();
        List<String> beta = new ArrayList<>();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(org.kylebeep.legacyconnector.loader.mapping.BetaMappings.RESOURCE)) {
            assumeTrue(in != null, "no Beta 1.7.3 table in this build");
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String[] p = l.split("\t");
                if (p.length >= 5 && p[0].equals("M") && p[1].equals("c") && p[2].indexOf('/') < 0 && p[3].length() <= 3 && !p[3].startsWith("<")) beta.add(p[2] + "\t" + p[3] + "\t" + p[4]);
            }
        }
        java.util.Collections.sort(beta);
        for (LegacyVersion folder : FOLDERS.keySet()) {
            Set<String> theirs = methods(folder), signatures = new HashSet<>();
            for (String m : theirs) signatures.add(m.substring(m.indexOf('\t') + 1));
            List<String[]> calls = new ArrayList<>();
            beta.stream().filter(theirs::contains).limit(26).forEach(m -> calls.add(m.split("\t")));
            int shared = calls.size(); // 65% of the names exist in the folder's release
            assertTrue(shared >= 8, folder.id() + " shares names with Beta: " + shared);
            // a signature the release has nowhere: the measure also counts a member inherited from another class
            beta.stream().filter(m -> !signatures.contains(m.substring(m.indexOf('\t') + 1)) && m.contains("L")).limit(Math.max(shared * 14 / 26, 20 - shared)).forEach(m -> calls.add(m.split("\t")));
            assertTrue(calls.size() >= 20, folder.id());
            Path file = McEarlyJarsTest.modJar(Files.createDirectories(dir.resolve(FOLDERS.get(folder))), "mod_Test.jar", calls);
            try (ZipFile zip = new ZipFile(file.toFile())) {
                assertTrue(McEarlyJars.misfiled(zip, folder), folder.id());
                if (folder == LegacyVersion.V1_0) assertTrue(McEarlyJars.measure(McEarlyJars.Era.V1_0, zip)[0] >= McEarlyJars.MIN_SHARE, "the chance hits alone would keep it in the folder");
            }
        }
    }

    /** Calls to {@code shared} methods both releases have and {@code own} ones only {@code of} has. */
    private static List<String[]> mixed(LegacyVersion of, LegacyVersion other, int shared, int own) throws IOException {
        Set<String> both = methods(of), only = methods(of);
        both.retainAll(methods(other));
        for (LegacyVersion v : FOLDERS.keySet()) if (v != of) only.removeAll(methods(v));
        List<String[]> calls = new ArrayList<>();
        both.stream().sorted().limit(shared).forEach(m -> calls.add(m.split("\t")));
        only.stream().sorted().limit(own).forEach(m -> calls.add(m.split("\t")));
        assertEquals(shared + own, calls.size());
        return calls;
    }

    /**
     * Over the real archives ({@code -Dmc.corpus=<dir>}, default {@code test-mods-mcarchive} of the checkout, gitignored; skipped without them), copied out of their version
     * folder so only the content speaks: no jar is taken as another of the four releases. Some archives of a release's category are for another one; they are listed.
     */
    @Test
    void noArchiveIsTakenForANeighbour(@TempDir Path dir) throws IOException {
        assumeTables();
        Path root = Path.of(System.getProperty("mc.corpus", "../test-mods-mcarchive"));
        List<String> wrong = new ArrayList<>();
        int all = 0;
        for (var e : FOLDERS.entrySet()) {
            Path folder = root.resolve(e.getValue());
            if (!Files.isDirectory(folder)) continue;
            int taken = 0, none = 0;
            List<Path> jars;
            try (var s = Files.list(folder)) {
                jars = s.filter(p -> p.toString().toLowerCase().endsWith(".zip") || p.toString().toLowerCase().endsWith(".jar")).sorted().toList();
            }
            for (Path p : jars) {
                Path copy = dir.resolve(p.getFileName());
                Files.copy(p, copy, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                LegacyJar jar;
                double[] shares = new double[4];
                try (ZipFile zip = new ZipFile(copy.toFile())) {
                    shares[0] = McEarlyJars.measure(McEarlyJars.Era.V1_0, zip)[0];
                    shares[1] = McEarlyJars.measure(McEarlyJars.Era.V1_1, zip)[0];
                    shares[2] = Mc125Jars.measure(zip)[0];
                    shares[3] = Mc132Jars.score(zip);
                    if (McEarlyJars.misfiled(zip, e.getKey())) System.out.println("NotchSourceRecognition misfiled: " + e.getValue() + "/" + p.getFileName() + String.format(java.util.Locale.ROOT, " Beta %.2f", BetaJars.betaShare(zip)));
                } catch (IOException ex) {
                    Files.delete(copy);
                    continue; // not a zip
                }
                all++;
                try {
                    jar = LegacyJarInspector.inspect(copy);
                } catch (IOException | RuntimeException ex) {
                    jar = null;
                }
                Files.delete(copy);
                String line = e.getValue() + "/" + p.getFileName() + " 1.0/1.1/1.2.5/1.3.2 = " + String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f %.2f", shares[0], shares[1], shares[2], shares[3]);
                LegacyVersion as = jar == null ? null : jar.sourceVersion;
                if (as == e.getKey()) taken++;
                else if (as == null) {
                    none++;
                    System.out.println("NotchSourceRecognition none: " + line + (jar == null ? "" : " hosted as " + jar.version.id()));
                } else wrong.add(line + " -> " + jar.versionEvidence);
            }
            System.out.println("NotchSourceRecognition " + e.getValue() + ": " + taken + " taken, " + none + " not hosted as one of the four, of " + jars.size());
        }
        // a 1.4.7 jar is none of the four
        if (Files.isDirectory(root.resolve("1.4.7"))) {
            List<Path> jars;
            try (var s = Files.list(root.resolve("1.4.7"))) {
                jars = s.filter(p -> p.toString().toLowerCase().endsWith(".zip") || p.toString().toLowerCase().endsWith(".jar")).sorted().toList();
            }
            List<String> claimed = new ArrayList<>();
            for (Path p : jars) {
                Path copy = dir.resolve(p.getFileName());
                Files.copy(p, copy, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                try {
                    LegacyJar jar = LegacyJarInspector.inspect(copy);
                    if (jar != null && jar.sourceVersion != null && FOLDERS.containsKey(jar.sourceVersion)) claimed.add(p.getFileName() + " -> " + jar.versionEvidence);
                } catch (IOException | RuntimeException ex) {
                    // unreadable
                }
                Files.delete(copy);
            }
            System.out.println("NotchSourceRecognition 1.4.7: " + claimed.size() + " of " + jars.size() + " taken for an older release");
            assertTrue(claimed.isEmpty(), "1.4.7 jars taken for an older release: " + claimed);
        }
        assumeTrue(all > 0, "no corpus at " + root);
        wrong.forEach(w -> System.out.println("NotchSourceRecognition other: " + w));
        // wrong only when the jar fits its own category's release at least as well as the one it was given to
        List<String> bad = wrong.stream().filter(w -> {
            String[] n = w.substring(w.indexOf("= ") + 2, w.indexOf(" -> ")).split(" ");
            int own = w.startsWith("1.0/") ? 0 : w.startsWith("1.1/") ? 1 : w.startsWith("1.2.5/") ? 2 : 3;
            int as = w.contains("-> Minecraft 1.0,") ? 0 : w.contains("-> Minecraft 1.1,") ? 1 : w.contains("-> Minecraft 1.2.5,") ? 2 : 3;
            // equal shares of 1.0 and 1.1 are the documented tie (the names agree, the newer table is used)
            return own <= 1 && as <= 1 ? Double.parseDouble(n[own]) > Double.parseDouble(n[as]) + 0.02 : Double.parseDouble(n[own]) >= Double.parseDouble(n[as]);
        }).toList();
        assertTrue(bad.isEmpty(), "taken for a neighbouring release: " + bad);
    }
}
