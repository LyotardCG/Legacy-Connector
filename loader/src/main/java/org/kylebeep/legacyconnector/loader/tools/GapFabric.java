package org.kylebeep.legacyconnector.loader.tools;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.kylebeep.legacyconnector.loader.LoaderFlags;
import org.kylebeep.legacyconnector.loader.fabric.FabricSource;
import org.kylebeep.legacyconnector.loader.fabric.FabricSurvey;
import org.kylebeep.legacyconnector.loader.fabric.GameCode;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.shim.ShimIndexGenerator;
import org.kylebeep.legacyconnector.loader.transform.SoftLink1201;

/**
 * The gap report of Fabric mods ({@code ./gradlew gapFabric}, called by {@code tools/compat/probe.py --mc "1.20.1 Fabric"}): the jars go through the real
 * translator as one set and every reference left is resolved as {@link Gap1201} does it for Forge jars, against Minecraft 1.21.1 with NeoForge, Forgified
 * Fabric API, Sinytra Connector, the layer's helpers and the other jars. Writes {@code <report>}, {@code <report>.detail.tsv} and {@code <report>.status.tsv}:
 * jar TAB {@code refused|version|failed} TAB why for a jar that was not translated, {@code needs} TAB id for a missing mod, {@code lost} TAB line for what the
 * translation took out.
 *
 * <p>usage: GapFabric &lt;shim-index.txt&gt; mc=1.20.1 report=file out=dir targets=a.jar,b.jar|@list installed=connector.jar;api.jar;...
 * [game=Mojang's jar;NeoForge's jar] &lt;Fabric jar&gt;...|@list
 */
public final class GapFabric {
    private GapFabric() {}

    public static void main(String[] args) throws Exception {
        LoaderFlags.GAP_TRANSLATE.set("true"); // before Gap1201 is loaded: a class of 1.21.1 is no name of an older version
        LoaderFlags.GAP_KEEP_NATIVE_LIBS.set("true"); // what an installed mod replaces is decided by Fabric's ids, in FabricSurvey
        ShimIndex index;
        try (InputStream in = Files.newInputStream(Path.of(args[0]))) {
            index = ShimIndex.read(in);
        }
        String layer = LoaderFlags.CHECK_LAYER_CLASSES.get();
        if (layer != null && !layer.isBlank()) SoftLink1201.layerIndex(ShimIndexGenerator.index(Path.of(layer), "org/kylebeep/legacyconnector/"));
        Map<String, String> given = new LinkedHashMap<>();
        List<Path> jars = new ArrayList<>();
        for (String arg : Arrays.asList(args).subList(1, args.length)) {
            var key = java.util.regex.Pattern.compile("(mc|report|out|targets|installed|game)=(.*)").matcher(arg);
            if (key.matches()) given.put(key.group(1), key.group(2));
            else if (arg.startsWith("@")) {
                for (String l : Files.readAllLines(Path.of(arg.substring(1)))) if (!l.isBlank()) jars.add(Path.of(l.trim()));
            } else jars.add(Path.of(arg));
        }
        for (String key : List.of("mc", "report", "out", "targets", "installed")) if (!given.containsKey(key)) throw new IllegalArgumentException(key + "=... is missing");
        FabricSource source = Arrays.stream(FabricSource.values()).filter(s -> s.mc.equals(given.get("mc"))).findAny()
                .orElseThrow(() -> new IllegalArgumentException("no Fabric lane for " + given.get("mc")));
        FabricSurvey survey = new FabricSurvey(source, paths(given.get("installed")), ToolTemp.createDirectory("gapfabric-"));
        if (!survey.complete()) throw new IllegalArgumentException("installed= must name Sinytra Connector and Forgified Fabric API");
        String targets = given.get("targets");
        if (targets.startsWith("@")) targets = String.join(",", Files.readAllLines(Path.of(targets.substring(1))));
        List<Path> two = given.containsKey("game") ? paths(given.get("game")) : List.of();
        if (two.size() != 2) System.out.println("without game=: injections that have no place in 1.21.1 are not looked for");
        try (GameCode game = two.size() == 2 ? new GameCode(two.get(0), two.get(1)) : GameCode.NONE) {
            report(survey, jars, targets, game, index, Files.createDirectories(Path.of(given.get("out"))), Path.of(given.get("report")),
                    "Gap report: Fabric " + source.mc + " jars against Minecraft 1.21.1 + NeoForge + Forgified Fabric API + Sinytra Connector\n");
        }
    }

    /** @param targets the game's jars and the layer's class folders, comma separated */
    public static void report(FabricSurvey survey, List<Path> jars, String targets, GameCode game, ShimIndex index, Path out, Path report, String title) throws IOException {
        StringBuilder all = new StringBuilder(targets);
        for (Path p : survey.linkTargets) all.append(',').append(p);
        Gap1201 gap = new Gap1201();
        gap.loadTargets(all.toString());
        List<FabricSurvey.Jar> set = survey.run(jars, game, index, out);
        List<Path> translated = new ArrayList<>();
        Map<Path, List<Path>> nested = new LinkedHashMap<>();
        Set<Path> libraries = new HashSet<>();
        Map<String, FabricSurvey.Stubs> stubs = new LinkedHashMap<>();
        List<String> status = new ArrayList<>();
        for (FabricSurvey.Jar jar : set) {
            String name = jar.file.getFileName().toString();
            switch (jar.state) {
                case TRANSLATED -> {
                    translated.add(jar.output);
                    nested.put(jar.output, jar.nested);
                    libraries.addAll(jar.libraries);
                    stubs.put(name, jar.stubs);
                    for (String id : jar.needs) status.add(line(name, "needs", id));
                    for (String lost : jar.report) status.add(line(name, "lost", lost));
                }
                case REFUSED -> status.add(line(name, "refused", jar.why));
                case OTHER_VERSION -> status.add(line(name, "version", jar.why));
                case FAILED -> status.add(line(name, "failed", jar.why));
            }
            if (jar.state != FabricSurvey.State.TRANSLATED) System.out.println("not translated: " + name + ": " + jar.why);
        }
        Files.write(report.resolveSibling(report.getFileName() + ".status.tsv"), status);
        gap.checkFabric(translated, survey.named, nested, libraries, stubs, report, title);
        System.out.println(translated.size() + " of " + set.size() + " jar(s) translated and checked");
    }

    private static String line(String jar, String kind, String text) {
        return jar + "\t" + kind + "\t" + text.replaceAll("[\t\r\n]+", " ");
    }

    private static List<Path> paths(String list) {
        return Arrays.stream(list.split(";")).filter(p -> !p.isBlank()).map(p -> Path.of(p.trim())).toList();
    }
}
