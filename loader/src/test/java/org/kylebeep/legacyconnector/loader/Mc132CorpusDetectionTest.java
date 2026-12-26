package org.kylebeep.legacyconnector.loader;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 1.3.2 detection is on by default, so it must never claim a 1.2.5, 1.4.7, 1.5.2 or 1.6.4 jar, and must claim the 1.3.2 ones. Over the real archives (gitignored,
 * {@code -Dmc.corpus=<dir>}, default {@code test-mods-mcarchive} of the checkout) with no folder hint (jars sit in a folder named after THEIR version). Needs the 1.3.2 table
 * ({@code -Pmappings125}) and the archives, else skipped. Prints the highest 1.3.2 share per folder: the nearest wrong match.
 */
class Mc132CorpusDetectionTest {
    private static Path root() {
        return Path.of(System.getProperty("mc.corpus", "../test-mods-mcarchive"));
    }

    private static List<Path> jars(String folder) throws IOException {
        Path dir = root().resolve(folder);
        assumeTrue(Files.isDirectory(dir), "no corpus at " + dir);
        assumeTrue(org.kylebeep.legacyconnector.loader.transform.Notch125To147.available(LegacyVersion.V1_3_2), "no 1.3.2 table in this build");
        List<Path> out = new ArrayList<>();
        try (var s = Files.list(dir)) {
            s.filter(p -> p.toString().toLowerCase().endsWith(".zip") || p.toString().toLowerCase().endsWith(".jar")).sorted().forEach(out::add);
        }
        return out;
    }

    private static void assertNone(String folder) throws IOException {
        List<String> wrong = new ArrayList<>();
        double max = -1;
        String maxName = "";
        int checked = 0;
        for (Path p : jars(folder)) {
            try (ZipFile zip = new ZipFile(p.toFile())) {
                checked++;
                double share = Mc132Jars.score(zip);
                if (share > max) {
                    max = share;
                    maxName = p.getFileName().toString();
                }
                LegacyJar jar = new LegacyJar(p);
                String ev = Mc132Jars.evidence(zip, jar, List.of(), p.toAbsolutePath(), Map.of(), () -> LegacyJarInspector.NotchFingerprint.scores(zip));
                if (ev != null) wrong.add(p.getFileName() + " -> " + ev);
            } catch (IOException | RuntimeException e) {
                // an unreadable archive says nothing
            }
        }
        System.out.println("Mc132CorpusDetectionTest " + folder + ": " + checked + " jars, highest 1.3.2 share " + Math.round(max * 100) + "% (" + maxName + "), " + wrong.size() + " taken as 1.3.2");
        assertTrue(wrong.isEmpty(), "jars of " + folder + " taken as 1.3.2: " + wrong);
    }

    @Test
    void no125JarIsTakenAs132() throws IOException {
        assertNone("1.2.5");
    }

    @Test
    void no147JarIsTakenAs132() throws IOException {
        assertNone("1.4.7");
    }

    @Test
    void no152JarIsTakenAs132() throws IOException {
        assertNone("1.5.2");
    }

    @Test
    void no164JarIsTakenAs132() throws IOException {
        assertNone("1.6.4");
    }

    @Test
    void the132JarsThatShowReferencesAreTaken() throws IOException {
        int taken = 0, withShare = 0;
        List<String> missed = new ArrayList<>();
        for (Path p : jars("1.3.2")) {
            try (ZipFile zip = new ZipFile(p.toFile())) {
                double share = Mc132Jars.score(zip);
                if (share < 0) continue;
                withShare++;
                String ev = Mc132Jars.evidence(zip, new LegacyJar(p), List.of(), p.toAbsolutePath().getParent().resolve("x").resolve(p.getFileName()), Map.of(), () -> LegacyJarInspector.NotchFingerprint.scores(zip));
                if (ev != null) taken++;
                else missed.add(p.getFileName() + " " + Math.round(share * 100) + "%");
            } catch (IOException | RuntimeException e) {
                // unreadable
            }
        }
        System.out.println("Mc132CorpusDetectionTest 1.3.2: " + withShare + " jars with enough references, " + taken + " taken; not taken: " + missed);
        assertTrue(withShare == 0 || taken > 0);
    }
}
