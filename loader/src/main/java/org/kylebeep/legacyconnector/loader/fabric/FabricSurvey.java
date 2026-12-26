package org.kylebeep.legacyconnector.loader.fabric;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.transform.LegacyJarTransformer;
import org.kylebeep.legacyconnector.loader.transform.NativeClasses1201;

/**
 * A folder of Fabric jars of one old version through the lane without a game, for the offline link check ({@code tools/GapFabric}, docs/wiki/Development.md): takes
 * and refuses jars by the rules of {@link FabricLane}, translates the rest as one set with {@link FabricTranslator}, and says for every jar what became of it.
 */
public final class FabricSurvey {
    /** What became of a jar; every jar given has one. */
    public enum State {
        /** Translated: the link check says the rest. */
        TRANSLATED,
        /** The lane does not take it, because something else takes its place. */
        REFUSED,
        /** The lane does not take it, because it is made for another game version or a newer Fabric Loader. */
        OTHER_VERSION,
        /** It could not be read, or its translation ended in an error. */
        FAILED
    }

    public static final class Jar {
        public final Path file;
        public State state = State.TRANSLATED;
        /** Why it was not translated; empty when it was. */
        public String why = "";
        /** Ids of mods it cannot start without and that neither the set nor the installed mods have: Connector stops the game at them. */
        public final Set<String> needs = new TreeSet<>();
        /** What the translation took out or made optional, one line each. */
        public final List<String> report = new ArrayList<>();
        public Path output;
        /** The jars inside it, at any depth. */
        public final List<Path> nested = new ArrayList<>();
        /** Those of them without Minecraft code, which the translation leaves alone: they answer the mod's references and are not checked themselves. */
        public final Set<Path> libraries = new HashSet<>();
        public Stubs stubs = new Stubs(Set.of(), Map.of(), Set.of());

        Jar(Path file) {
            this.file = file;
        }

        private void out(State state, String why) {
            this.state = state;
            this.why = why;
        }
    }

    /** The symbols the translation put stand-ins for, in the jar and the jars inside it ({@code kind symbol}), where they are, and those in mixins. */
    public record Stubs(Set<String> symbols, Map<String, Set<String>> sites, Set<String> mixinSymbols) {}

    /** What the game itself, Connector and Forgified Fabric API answer to (after {@link FabricMetadata#hosted} made one of Fabric API's modules). */
    private static final Set<String> PLATFORM = Set.of("minecraft", "java", "fabricloader", "fabric_api", "fabric", "fabric_renderer_indigo", "mixinextras");

    private final FabricSource source;
    private final Path work;
    private final Path connector;
    private final List<Path> natives = new ArrayList<>();
    private final Map<String, String> installed = new HashMap<>();
    /** The installed mods as the link check reads them: Connector, Fabric API and its modules, and Fabric libraries renamed to Mojang's names. */
    public final List<Path> linkTargets = new ArrayList<>();
    /** The jars as the name step left them (Mojang's names of the old version), the nested ones too. */
    public final List<Path> named = new ArrayList<>();
    private FabricNameTable table;

    /**
     * @param files Sinytra Connector, Forgified Fabric API and other mods for 1.21.1 that are installed beside the set
     * @param work  an empty folder, the caller's to delete
     */
    public FabricSurvey(FabricSource source, List<Path> files, Path work) throws IOException {
        this.source = source;
        this.work = work;
        this.connector = files.stream().filter(f -> FabricLibraryHints.connectorLoader(List.of(f)) != null).findFirst().orElse(null);
        List<Path> fabric = new ArrayList<>();
        for (Path file : files) {
            linkTargets.add(file);
            if (file.equals(connector)) continue;
            List<Path> all = new ArrayList<>(List.of(file));
            all.addAll(unpacked(file, "installed"));
            natives.addAll(all);
            if (FabricLibraries.is(file)) {
                fabric.addAll(all);
                linkTargets.remove(file);
                FabricLane.idsOf(file).forEach((id, why) -> installed.put(id, why));
            } else linkTargets.addAll(all.subList(1, all.size()));
        }
        NativeClasses1201.setJars(natives, FabricLane.names(connector));
        // a Fabric library's jar has intermediary names; the translated mods call it by Mojang's
        for (Path jar : fabric) linkTargets.add(renamed(jar));
    }

    /** @param table the name table instead of the packed one (tests) */
    FabricSurvey table(FabricNameTable table) {
        this.table = table;
        return this;
    }

    /** Whether Connector and Forgified Fabric API are among the installed mods: without them the check would count their classes as missing. */
    public boolean complete() {
        return connector != null && natives.stream().anyMatch(n -> has(n, "net/fabricmc/fabric/api/"));
    }

    /** Translates the set into {@code out}; the result has every jar given, in that order. */
    public List<Jar> run(List<Path> files, GameCode game, ShimIndex shim, Path out) throws IOException {
        // a fault of the build, not of the mods: no result at all instead of a set that failed
        FabricNameTable names = table != null ? table : FabricNameTable.get(source.mc);
        if (!names.available()) throw new IOException("this build has no names of Fabric mods for Minecraft " + source.mc + " (" + FabricNameTable.resource(source.mc) + ")");
        // again: whoever indexed the link targets in between may have set lists of its own
        NativeClasses1201.setJars(natives, FabricLane.names(connector));
        NativeClasses1201.setPlainJars(List.of());
        List<Jar> all = new ArrayList<>();
        for (Path f : files) all.add(new Jar(f));
        Map<Jar, FabricMetadata> metas = choose(all);
        Map<String, ClassInfo> platform = FabricLane.mixinAdditions(natives);
        Path units = Files.createDirectories(work.resolve("translate"));
        FabricTranslator translator = new FabricTranslator(shim, units, table).platform(platform).game(game).installed(installed);
        for (Jar jar : all) {
            if (jar.state != State.TRANSLATED) continue;
            try {
                translator.add(jar.file, source);
            } catch (IOException | RuntimeException e) {
                jar.out(State.FAILED, "could not be read: " + e);
            }
        }
        needs(all, metas);
        int done = 0;
        long start = System.nanoTime();
        for (Jar jar : all) {
            if (jar.state != State.TRANSLATED) continue;
            FabricTranslator.Result r = translator.translate(jar.file, out, null, null);
            if (r.failure != null) {
                jar.out(State.FAILED, r.failure.toString());
                Files.deleteIfExists(r.output);
            } else {
                jar.output = r.output;
                jar.report.addAll(r.report);
                jar.stubs = stubs(r.units);
                for (Path inner : unpacked(r.output, "nested")) {
                    jar.nested.add(inner);
                    if (!translated(inner)) jar.libraries.add(inner);
                }
            }
            if (++done % 25 == 0) System.out.println("translated " + done + " jar(s) in " + (System.nanoTime() - start) / 1_000_000_000L + " s");
        }
        try (Stream<Path> left = Files.walk(units)) {
            left.filter(p -> p.toString().endsWith(".jar")).sorted().forEach(named::add);
        }
        return all;
    }

    /** {@link FabricLane#collect}'s rules: which jars the lane takes. */
    private Map<Jar, FabricMetadata> choose(List<Jar> all) {
        String loader = connector == null ? null : FabricLibraryHints.connectorLoader(List.of(connector));
        Map<Jar, FabricMetadata> metas = new LinkedHashMap<>();
        Map<String, Jar> byId = new HashMap<>();
        for (Jar jar : all) {
            FabricMetadata meta = FabricMetadata.of(jar.file);
            if (meta == null) {
                jar.out(State.REFUSED, "no fabric.mod.json that can be read");
                continue;
            }
            metas.put(jar, meta);
            String id = key(meta.id()), tooNew = FabricLibraryHints.tooNew(jar.file, meta, loader);
            if (has(jar.file, "META-INF/neoforge.mods.toml") || has(jar.file, "META-INF/mods.toml")) jar.out(State.REFUSED, "it has a Forge or NeoForge part, which is loaded instead");
            else if (id.equals("fabric_api") || id.equals("fabric")) jar.out(State.REFUSED, "Forgified Fabric API for 1.21.1 takes its place");
            else if (installed.keySet().stream().anyMatch(i -> key(i).equals(id))) jar.out(State.REFUSED, "its build for Minecraft 1.21.1 takes its place");
            else if (!meta.isFor(source, true)) jar.out(State.OTHER_VERSION, "its fabric.mod.json is for another Minecraft version than " + source.mc);
            else if (tooNew != null) jar.out(State.OTHER_VERSION, tooNew);
            else {
                Jar other = byId.get(id);
                if (other != null) {
                    boolean newer = FabricVersions.compare(meta.version(), metas.get(other).version()) > 0;
                    (newer ? other : jar).out(State.REFUSED, "the same mod as " + (newer ? jar : other).file.getFileName() + ", which is used");
                    if (!newer) continue;
                }
                byId.put(id, jar);
            }
        }
        return metas;
    }

    private void needs(List<Jar> all, Map<Jar, FabricMetadata> metas) {
        Set<String> there = new HashSet<>(PLATFORM);
        for (String id : installed.keySet()) there.add(key(id));
        for (Jar jar : all) {
            if (jar.state != State.TRANSLATED) continue;
            for (String id : FabricLibraries.ids(metas.get(jar))) there.add(key(id));
            for (String id : FabricLibraries.nestedIds(jar.file)) there.add(key(id));
        }
        for (Jar jar : all) {
            if (jar.state != State.TRANSLATED) continue;
            for (String id : FabricMetadata.parse(metas.get(jar).hosted()).depends()) if (!there.contains(key(id))) jar.needs.add(id);
        }
    }

    private static Stubs stubs(List<LegacyJarTransformer.Result> units) {
        Set<String> symbols = new TreeSet<>(), mixins = new TreeSet<>();
        Map<String, Set<String>> sites = new TreeMap<>();
        for (LegacyJarTransformer.Result unit : units) {
            symbols.addAll(unit.softSymbols);
            mixins.addAll(unit.softMixinSymbols);
            unit.softSites.forEach((symbol, at) -> sites.computeIfAbsent(symbol, k -> new TreeSet<>()).addAll(at));
        }
        return new Stubs(symbols, sites, mixins);
    }

    private int folders;

    /** The jars inside a jar, at any depth the lane looks into, unpacked. */
    private List<Path> unpacked(Path jar, String name) throws IOException {
        List<Path> out = new ArrayList<>(), level = List.of(jar);
        for (int depth = 0; depth < 4 && !level.isEmpty(); depth++) {
            List<Path> next = new ArrayList<>();
            for (Path outer : level) if (holdsJars(outer)) next.addAll(FabricLane.modules(outer, Files.createDirectories(work.resolve(name).resolve(String.valueOf(folders++)))));
            out.addAll(next);
            level = next;
        }
        return out;
    }

    private static boolean holdsJars(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.stream().anyMatch(e -> e.getName().endsWith(".jar"));
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Whether the entry, or anything in the folder, is in the jar. */
    private static boolean has(Path jar, String entry) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return entry.endsWith("/") ? zip.stream().anyMatch(e -> e.getName().startsWith(entry)) : zip.getEntry(entry) != null;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Whether the translator wrote the jar (its provenance is in the manifest); a nested library without Minecraft code stays as it is. */
    private static boolean translated(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry e = zip.getEntry("META-INF/MANIFEST.MF");
            if (e == null) return false;
            try (InputStream in = zip.getInputStream(e)) {
                return new Manifest(in).getMainAttributes().getValue("LegacyConnector-Source") != null;
            }
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private Path renamed(Path jar) throws IOException {
        Path out = Files.createDirectories(work.resolve("renamed").resolve(String.valueOf(folders++))).resolve(jar.getFileName().toString());
        try (ZipFile zip = new ZipFile(jar.toFile()); OutputStream file = Files.newOutputStream(out); ZipOutputStream to = new ZipOutputStream(file)) {
            to.setLevel(1);
            for (var en = zip.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class")) continue;
                byte[] data;
                try (InputStream in = zip.getInputStream(e)) {
                    data = in.readAllBytes();
                }
                to.putNextEntry(new ZipEntry(e.getName()));
                to.write(NativeClasses1201.named(data));
                to.closeEntry();
            }
        }
        return out;
    }

    private static String key(String id) {
        return id.replace('-', '_');
    }
}
