package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Jars of the other versions keep their version when 1.13.2 is recognised: every jar of the folders in {@code LC_NEIGHBOUR_CORPORA} (separated by {@code ;}, searched
 * recursively; the jars are gitignored, so this runs by hand) is inspected with the switch off and on.
 */
@EnabledIfEnvironmentVariable(named = "LC_NEIGHBOUR_CORPORA", matches = ".+")
class Mc1132CorpusNeighboursTest {
    private static final String SWITCH = "legacyconnector.mc1132";

    @AfterEach
    void reset() {
        System.clearProperty(SWITCH);
    }

    @Test
    void neighboursKeepTheirVersion() throws IOException {
        List<String> changed = new ArrayList<>();
        Map<String, Integer> counts = new TreeMap<>();
        for (String dir : System.getenv("LC_NEIGHBOUR_CORPORA").split(";")) {
            List<Path> jars;
            try (Stream<Path> s = Files.walk(Path.of(dir))) {
                jars = s.filter(p -> p.toString().endsWith(".jar")).sorted().toList();
            }
            for (Path jar : jars) {
                System.setProperty(SWITCH, "false");
                String off = version(jar);
                System.setProperty(SWITCH, "true");
                String on = version(jar);
                counts.merge(Path.of(dir).getFileName() + " " + on, 1, Integer::sum);
                if (!on.equals(off)) changed.add(jar + ": " + off + " -> " + on);
            }
        }
        System.out.println("Neighbour corpora: " + counts);
        assertTrue(changed.isEmpty(), "jars whose version changed:\n" + String.join("\n", changed));
    }

    private static String version(Path path) {
        try {
            LegacyJar jar = LegacyJarInspector.inspect(path);
            return jar == null ? "none" : jar.version + "/" + jar.sourceVersion;
        } catch (IOException | RuntimeException e) {
            return "error " + e.getClass().getSimpleName();
        }
    }
}
