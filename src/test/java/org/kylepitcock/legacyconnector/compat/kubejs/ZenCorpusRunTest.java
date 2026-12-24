package org.kylepitcock.legacyconnector.compat.kubejs;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.compat.kubejs.ZenHarness.FakeHost;

/**
 * Executes a corpus of real modpack scripts (user-supplied, never in the repository; see {@code zen/ZenCorpusTest}) through the
 * runtime, one pack folder at a time (the first folder level under the corpus), with every mod reported as loaded. Prints calls by
 * kind, members nothing answered, losses, unsupported statements and script errors; the fake game knows every item, so item-lookup
 * failures do not show here. A report, not a gate: the corpus mixes packs and add-ons that are not present.
 */
class ZenCorpusRunTest {
    private static final Path CORPUS = Path.of(org.kylepitcock.legacyconnector.core.flags.Flags.ZS_CORPUS.get("test-mods-zs"));

    private static int count(String s, String part) {
        int n = 0;
        for (int i = s.indexOf(part); i >= 0; i = s.indexOf(part, i + 1)) n++;
        return n;
    }

    @Test
    void corpusExecutes() throws IOException {
        assumeTrue(Files.isDirectory(CORPUS), "no ZenScript corpus at " + CORPUS);
        Map<String, Map<String, String>> packs = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(CORPUS)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".zs")).sorted().toList()) {
                String rel = CORPUS.relativize(file).toString().replace('\\', '/');
                String pack = rel.contains("/") ? rel.substring(0, rel.indexOf('/')) : "";
                String version = rel.contains("1.7.10") ? "1.7.10" : "1.12.2";
                // the path below the pack's scripts folder, as legacy-scripts/<version>/ would hold it (cross-file names: scripts.a.b)
                int scripts = rel.lastIndexOf("/scripts/");
                String inFolder = scripts >= 0 ? rel.substring(scripts + "/scripts/".length()) : rel;
                packs.computeIfAbsent(pack, k -> new LinkedHashMap<>()).putIfAbsent(version + "/" + inFolder, Files.readString(file));
            }
        }
        Map<String, Integer> calls = new TreeMap<>(), unresolved = new TreeMap<>(), losses = new TreeMap<>(), modern = new TreeMap<>();
        List<String> errors = new ArrayList<>(), unsupported = new ArrayList<>();
        int files = 0, ran = 0, skipped = 0, recipes = 0;
        for (var pack : packs.values()) {
            FakeHost host = new FakeHost();
            host.allMods = true;
            ZenChanges c;
            try {
                c = ZenHarness.run(host, pack);
            } catch (RuntimeException e) {
                errors.add("load " + pack.keySet().iterator().next() + ": " + e);
                continue;
            }
            files += pack.size();
            ran += c.ran.size();
            skipped += c.skipped.size();
            recipes += c.recipes.size();
            c.calls.forEach((k, v) -> calls.merge(k, v, Integer::sum));
            c.unresolved.forEach((k, v) -> unresolved.merge(k, v, Integer::sum));
            c.losses.forEach((k, v) -> losses.merge(k, v, Integer::sum));
            // parts that took a native 1.21.1 form
            modern.merge("tooltip changes (sent to clients)", c.tooltips.size(), Integer::sum);
            modern.merge("item properties (default components)", c.properties.size(), Integer::sum);
            modern.merge("loot changes (loot modifiers)", c.loot.size(), Integer::sum);
            modern.merge("entity drop changes (living drops)", c.drops.size(), Integer::sum);
            modern.merge("language entries (client resources)", c.languages.size(), Integer::sum);
            modern.merge("fuels on ore entries' tags", (int) c.fuels.keySet().stream().filter(k -> k.startsWith("#")).count(), Integer::sum);
            c.legacyProperties.forEach(p -> modern.merge("legacy-hosted " + p.kind() + " " + p.property(), 1, Integer::sum));
            for (ZenChanges.Recipe r : c.recipes.values()) {
                String json = r.json().toString();
                if (json.contains("\"remainders\"")) modern.merge("recipes with remainder rules", 1, Integer::sum);
                modern.merge("script ingredients (damage, data, liquid)", count(json, "\"type\":\"legacyconnector:script\""), Integer::sum);
                modern.merge("component ingredients", count(json, "\"type\":\"neoforge:components\""), Integer::sum);
                if (r.json().has("result") && r.json().get("result").isJsonObject() && r.json().getAsJsonObject("result").has("components"))
                    modern.merge("results with components", 1, Integer::sum);
            }
            c.functions.values().forEach(h -> modern.merge("script functions kept (" + h.kind() + ")", 1, Integer::sum));
            errors.addAll(c.errors);
            unsupported.addAll(c.unsupported);
        }
        StringBuilder out = new StringBuilder("ZenScript corpus run: ").append(files).append(" files, ").append(ran).append(" ran, ")
                .append(skipped).append(" skipped, ").append(recipes).append(" recipes, ").append(errors.size()).append(" errors, ")
                .append(unsupported.size()).append(" unsupported\n");
        out.append("calls:\n");
        calls.forEach((k, v) -> out.append("  ").append(k).append(" ").append(v).append('\n'));
        out.append("unresolved:\n");
        unresolved.forEach((k, v) -> out.append("  ").append(k).append(" ").append(v).append('\n'));
        out.append("losses:\n");
        losses.forEach((k, v) -> out.append("  ").append(k).append(" ").append(v).append('\n'));
        out.append("native forms:\n");
        modern.forEach((k, v) -> out.append("  ").append(k).append(" ").append(v).append('\n'));
        out.append("unsupported:\n");
        unsupported.forEach(u -> out.append("  ").append(u).append('\n'));
        out.append("errors:\n");
        errors.forEach(e -> out.append("  ").append(e).append('\n'));
        System.out.println(out);
        Path report = Path.of("build", "reports", "zen-corpus-run.txt");
        Files.createDirectories(report.getParent());
        Files.writeString(report, out);
    }
}
