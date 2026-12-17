package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

/** The night-config answer and the tolerant reader's answer agree on every mods.toml of the local 1.20.1 corpus (skipped when the corpus is not there). */
class ModsTomlCorpusTest {
    private static Path corpus() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path c = p.resolve("test-mods-1201-corpus");
            if (Files.isDirectory(c)) return c;
            Path main = p.resolve("../../../test-mods-1201-corpus").normalize();
            if (Files.isDirectory(main)) return main;
        }
        return null;
    }

    @Test
    void bothReadersAgreeOnTheCorpus() throws IOException {
        Path dir = corpus();
        assumeTrue(dir != null);
        int files = 0, richer = 0;
        StringBuilder diffs = new StringBuilder();
        try (var jars = Files.list(dir)) {
            for (Path jar : jars.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                try (ZipFile z = new ZipFile(jar.toFile())) {
                    for (String entry : List.of("META-INF/mods.toml", "META-INF/neoforge.mods.toml")) {
                        var e = z.getEntry(entry);
                        if (e == null) continue;
                        String toml = new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8);
                        files++;
                        // night-config may find MORE (inline `mods = [ { modId = .. } ]` tables the line reader cannot see), never fewer
                        var ids = ModsToml.modIds(toml);
                        var deps = new TreeSet<>(ModsToml.dependencies(toml).keySet());
                        if (!ids.containsAll(modIdsTolerant(toml)) || !deps.containsAll(depsTolerant(toml)))
                            diffs.append(jar.getFileName()).append(' ').append(entry).append('\n');
                        else if (!ids.equals(modIdsTolerant(toml)) || !deps.equals(new TreeSet<>(depsTolerant(toml)))) richer++;
                    }
                } catch (IOException ignored) {
                    // not a readable jar
                }
            }
        }
        System.out.println("mods.toml files compared: " + files + ", night-config found more ids than the tolerant reader in " + richer);
        assertEquals("", diffs.toString());
    }

    private static List<String> modIdsTolerant(String toml) {
        return ModsToml.parseTolerant(toml).stream().filter(t -> t.name().equals("mods") && t.values().containsKey("modId")).map(t -> t.values().get("modId")).toList();
    }

    private static List<String> depsTolerant(String toml) {
        return ModsToml.parseTolerant(toml).stream().filter(t -> t.name().startsWith("dependencies") && t.values().containsKey("modId"))
                .map(t -> t.values().get("modId").toLowerCase(java.util.Locale.ROOT)).toList();
    }
}
