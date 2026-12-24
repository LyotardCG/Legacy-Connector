package org.kylepitcock.legacyconnector.compat.kubejs.zen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Translates a corpus of real modpack scripts (CraftTweaker 4 for 1.12.2, MineTweaker 3 for 1.7.10) when it is present on
 * this machine; the scripts are user-supplied and never part of the repository. Every file must translate without a
 * diagnostic (apart from {@link #ALLOWED}) and Rhino must accept every output. Folders whose path contains "1.7.10" are
 * translated as 1.7.10 scripts, all others as 1.12.2. The folder can be moved with {@code -Dlegacyconnector.zsCorpus=<dir>}.
 */
class ZenCorpusTest {

    private static final Path CORPUS = Path.of(org.kylepitcock.legacyconnector.core.flags.Flags.ZS_CORPUS.get("test-mods-zs"));

    /**
     * Diagnostics accepted in the corpus: file path relative to the corpus (forward slashes) -> exact diagnostic messages.
     * Empty: every corpus script currently translates without a diagnostic, so a new one is a regression. An entry needs a
     * reason in a comment, for example a script that also fails under the original CraftTweaker.
     */
    private static final Map<String, Set<String>> ALLOWED = Map.of();

    @Test
    void corpusTranslatesWithoutDiagnostics() throws IOException {
        assumeTrue(Files.isDirectory(CORPUS), "no ZenScript corpus at " + CORPUS);
        List<Path> files;
        try (Stream<Path> walk = Files.walk(CORPUS)) {
            files = walk.filter(p -> p.toString().endsWith(".zs")).sorted().toList();
        }
        assumeTrue(!files.isEmpty(), "the corpus folder has no .zs files");
        int statements = 0;
        int lines = 0;
        Map<String, Integer> byKind = new TreeMap<>();
        Map<String, Integer> byVersion = new TreeMap<>();
        List<String> unexpected = new ArrayList<>();
        List<String> syntax = new ArrayList<>();
        for (Path file : files) {
            String rel = CORPUS.relativize(file).toString().replace('\\', '/');
            String version = rel.contains("1.7.10") ? "1.7.10" : "1.12.2";
            String source = Files.readString(file);
            ZenTranslator.Result r = ZenTranslator.translate(source, version, rel);
            statements += ZenTranslator.countStatements(source);
            lines += (int) source.lines().count();
            byVersion.merge(version, 1, Integer::sum);
            for (ZenTranslator.Diagnostic d : r.diagnostics()) {
                byKind.merge(d.kind(), 1, Integer::sum);
                if (!ALLOWED.getOrDefault(rel, Set.of()).contains(d.message())) {
                    unexpected.add(rel + ":" + d.line() + ": " + d.message());
                }
            }
            String error = RhinoCheck.syntaxError(r.js(), rel + ".js");
            if (error != null) {
                syntax.add(rel + ": " + error);
            }
        }
        System.out.println("ZenScript corpus: " + files.size() + " files " + byVersion + ", " + lines + " lines, " + statements
                + " statements, diagnostics by kind " + byKind + ", Rhino syntax errors " + syntax.size());
        unexpected.forEach(u -> System.out.println("  " + u));
        syntax.forEach(s -> System.out.println("  " + s));
        assertEquals(List.of(), syntax, "Rhino rejects translated corpus files");
        assertEquals(List.of(), unexpected, "diagnostics outside the allowlist");
    }
}
