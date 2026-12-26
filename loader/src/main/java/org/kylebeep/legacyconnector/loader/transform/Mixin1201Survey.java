package org.kylebeep.legacyconnector.loader.transform;

import org.kylebeep.legacyconnector.loader.LegacyJarInspector;
import org.kylebeep.legacyconnector.loader.LoaderFlags;
import org.kylebeep.legacyconnector.loader.tools.Gap1201;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipFile;

/**
 * Offline measurement of the mixin target proof on local Forge jars of the in-place pipeline (1.20.1 and older; no game): how many injection selectors of their mixin
 * classes are exact in 1.21.1, repaired by re-signing, dropped, or not provable, with the report lines of the repaired and dropped ones.
 * The jars go through the real translator as one mod set, so the numbers are the translator's own.
 *
 * <p>usage: {@code Mixin1201Survey <report.txt> <jar-or-dir>...}
 */
public final class Mixin1201Survey {
    private Mixin1201Survey() {}

    public static void main(String[] args) throws Exception {
        List<Path> jars = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            Path p = Path.of(args[i]);
            if (Files.isDirectory(p)) {
                try (var s = Files.list(p)) {
                    s.filter(x -> x.toString().endsWith(".jar")).sorted().forEach(jars::add);
                }
            } else jars.add(p);
        }
        StringBuilder out = new StringBuilder();
        Mixin1201.Stats total = new Mixin1201.Stats();
        int jarsWithMixins = 0;
        int sampleSize = LoaderFlags.SURVEY_SAMPLE.getInt(30);
        Mixin1201.Stats sample = new Mixin1201.Stats();
        List<Path> forge = new ArrayList<>();
        for (Path jar : jars) {
            try (ZipFile z = new ZipFile(jar.toFile())) {
                // a Fabric/Quilt-only jar (Yarn or intermediary names) is not a Forge mod: the layer never translates it, its mixins are no gap
                if (z.getEntry("META-INF/mods.toml") == null && z.getEntry("META-INF/neoforge.mods.toml") == null
                        && (z.getEntry("fabric.mod.json") != null || z.getEntry("quilt.mod.json") != null)) {
                    out.append(jar.getFileName()).append(": skipped (Fabric/Quilt jar)\n");
                    continue;
                }
                if (LegacyJarInspector.inspect(jar) == null) {
                    out.append(jar.getFileName()).append(": skipped (no legacy mod)\n");
                    continue;
                }
                if (Gap1201.nativeReplaced(jar)) {
                    // never translated beside its native build: the tables rewrite its callers, and its own classes with them (one became java/lang/Object)
                    out.append(jar.getFileName()).append(": skipped (replaced by its native 1.21.1 build)\n");
                    continue;
                }
                forge.add(jar);
            } catch (IOException | RuntimeException e) {
                out.append(jar.getFileName()).append(": ERROR ").append(e).append('\n');
            }
        }
        // the translator itself, not a copy of its steps: refmap names, retyped classes, moved mixins and older versions' stages count as they do in the game
        Map<Path, Mixin1201.Stats> stats = new ConcurrentHashMap<>();
        List<Path> translated = Gap1201.translated(forge, (jar, r) -> stats.put(jar, r.mixins == null ? new Mixin1201.Stats() : r.mixins));
        // -Pgap.translated.dir keeps them (for mixinCheck)
        if (LoaderFlags.GAP_TRANSLATED_DIR.get() == null) for (Path t : translated) Files.deleteIfExists(t);
        for (Path jar : forge) {
            Mixin1201.Stats st = stats.get(jar);
            if (st == null) {
                out.append(jar.getFileName()).append(": ERROR not translated\n");
                continue;
            }
            if (st.mixinClasses == 0) continue;
            jarsWithMixins++;
            var c = st.repair;
            out.append(jar.getFileName()).append(": ").append(st.mixinClasses).append(" mixins; exact ").append(c.exact).append(", repaired ").append(c.repaired)
                    .append(", dropped ").append(c.dropped).append(", unproven ").append(c.unproven).append("; @At exact ").append(c.atExact).append(", repaired ").append(c.atRepaired)
                    .append(", dropped ").append(c.atDropped).append(", mixin classes dropped ").append(st.droppedClasses.size()).append('\n');
            for (String n : c.notes) out.append("    ").append(n).append('\n');
            // machine-readable lines for tools/dev/mixin_census_1201.py
            for (String d : c.droppedTargets) out.append("@DROP\t").append(jar.getFileName()).append('\t').append(d).append('\n');
            // a Forge class as target is mapped to its NeoForge/facade home by the real transformer (not provable here): listed apart, not a gap
            for (String d : st.dropped) out.append(d.contains("(target net/minecraftforge/") ? "@FORGE\t" : "@CLASS\t").append(jar.getFileName()).append('\t').append(d).append('\n');
            total.mixinClasses += st.mixinClasses;
            total.droppedClasses.addAll(st.droppedClasses);
            total.repair.exact += c.exact;
            total.repair.repaired += c.repaired;
            total.repair.dropped += c.dropped;
            total.repair.unproven += c.unproven;
            total.repair.atExact += c.atExact;
            total.repair.atRepaired += c.atRepaired;
            total.repair.atDropped += c.atDropped;
            if (jarsWithMixins <= sampleSize) {
                sample.repair.exact += c.exact;
                sample.repair.repaired += c.repaired;
                sample.repair.dropped += c.dropped;
                sample.repair.unproven += c.unproven;
                sample.repair.atExact += c.atExact;
                sample.repair.atRepaired += c.atRepaired;
                sample.repair.atDropped += c.atDropped;
            }
        }
        var c = total.repair;
        String head = jars.size() + " jars, " + jarsWithMixins + " with mixin classes, " + total.mixinClasses + " mixin classes (" + total.droppedClasses.size() + " dropped as a whole)\n"
                + "injection selectors: exact " + c.exact + ", repaired " + c.repaired + ", dropped " + c.dropped + ", not provable (kept) " + c.unproven + "\n"
                + "@At targets: exact " + c.atExact + ", repaired " + c.atRepaired + ", dropped " + c.atDropped + "\n"
                + "first " + sampleSize + " jars with mixins: injection selectors exact " + sample.repair.exact + ", repaired " + sample.repair.repaired + ", dropped " + sample.repair.dropped
                + ", not provable " + sample.repair.unproven + "; @At exact " + sample.repair.atExact + ", repaired " + sample.repair.atRepaired + ", dropped " + sample.repair.atDropped + "\n\n";
        Files.writeString(Path.of(args[0]), head + out);
        System.out.println(head);
    }
}
