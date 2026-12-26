package org.kylebeep.legacyconnector.loader.fabric;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.ModLoadingIssue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric mods that ended the last start. Sinytra Connector stops the whole game when it cannot transform one jar, when a mixin has no place or when an
 * entrypoint throws, and says so in FML's loading errors. When the game closes with such errors, the jars they name are noted in
 * {@code .legacyconnector/fabric-failed.tsv}, and the next start leaves them out with a line in the report ({@code versions.fabric1201.leaveOutFailed}).
 *
 * <p>A jar gets another try when it, Legacy Connector or, after a missing class or dependency, the set of installed files changes. A mod that has once
 * finished loading in this game folder is never left out: a world may hold its blocks, which would be lost without it.
 */
final class FailedStarts {
    static final String FILE = "fabric-failed.tsv";
    /** Written by the runtime at the end of loading (Forge1201Runtime): one id per line. */
    static final String WORKED = "fabric-worked.txt";
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final Pattern JAR = Pattern.compile("(?:Error transforming file|Mod file)\\s+(?:\u00a7.)?([^\\s\u00a7]+)");
    private static final Pattern ID = Pattern.compile("provided by '([^']+)'|(?m:^)\\W*Mod '[^'\\n]*' \\(([\\w-]+)\\) \\S+ requires| from mod ([\\w-]+)");
    /** A trace's heading that a mixin error begins, and the mod it names. */
    private static final Pattern MIXIN = Pattern.compile("^(?:Caused by: )?[\\w.$]*(?:[Mm]ixin|Injection)[\\w.$]*: .*? from mod ([\\w-]+)");
    /** Errors of code that does not fit the game, as a trace's heading. */
    private static final Pattern LINKAGE = Pattern.compile("^(?:Caused by: )?(?:java\\.lang\\.ExceptionInInitializerError: Exception )?java\\.lang\\.(?:NoSuchMethodError|NoSuchFieldError|NoClassDefFoundError|ClassNotFoundException"
            + "|AbstractMethodError|IncompatibleClassChangeError|IllegalAccessError|VerifyError|BootstrapMethodError)\\b");
    /** The mod of a stack frame: its own module, or a mixin handler merged into the game ({@code handler$dkp000$mymod$register}). */
    private static final Pattern MERGED = Pattern.compile("[\\w]+\\$[a-z]{3}\\w{3}\\$([\\w-]+?)\\$[\\w$]+\\("), MODULE = Pattern.compile("^\\s*at TRANSFORMER/([\\w-]+)@");
    /** The class of a frame in the game's (or another mod's) code. */
    private static final Pattern PLACE = Pattern.compile("^\\s*at TRANSFORMER/[^/\\s]+/([\\w.$]+)\\.[\\w$<>]+\\(");
    /** The name of the member or class such an error misses. */
    private static final Pattern LACKS = Pattern.compile("member field '[^']* ([\\w$]+)'|'[^'(]*?([\\w$<>]+)\\([^']*'|(?:NoClassDefFoundError|ClassNotFoundException): ([\\w$]+[./][\\w./$]+)");
    private static final Pattern MISSING = Pattern.compile("ClassNotFoundException|NoClassDefFoundError| requires |depend");

    private final Path dir;
    private final String build, installed;
    private final Map<String, String> reasons = new HashMap<>();
    private final Set<String> worked = new HashSet<>();
    /** The jars handed to Connector: installed jar to translated jar. */
    private final Map<Path, Path> translated = java.util.Collections.synchronizedMap(new LinkedHashMap<>());
    /** Traces of exceptions no code caught: a mixin that cannot be applied to a class of the game's start ends a server that way. */
    private final List<String> uncaught = java.util.Collections.synchronizedList(new ArrayList<>());

    /**
     * @param dir       {@code .legacyconnector}
     * @param installed what stands for the set of installed files
     */
    FailedStarts(Path dir, String build, String installed) {
        this.dir = dir;
        this.build = build == null ? "" : build.strip();
        this.installed = installed;
        for (String l : lines(dir.resolve(WORKED))) worked.add(l.strip());
        for (String l : lines(dir.resolve(FILE))) {
            String[] p = l.split("\t", 4);
            if (p.length == 4 && p[1].equals(this.build) && (p[2].equals("-") || p[2].equals(installed))) reasons.put(p[0], p[3]);
        }
    }

    /** Why the jar stays out of this start, or null. */
    String reason(Path jar, String id) {
        String why = reasons.get(identity(jar));
        if (why == null) return null;
        if (!worked.contains(key(id))) return "it ended the last start (" + why + "); it is tried again after an update of it or of Legacy Connector, "
                + "or when .legacyconnector/" + FILE + " is deleted";
        LOG.warn("Legacy Connector: {} ended the last start ({}). It is loaded again because it has worked here before and a world may hold its content;"
                + " take the jar out yourself to start without it", jar.getFileName(), why);
        return null;
    }

    /** Where the translated jar is, whose mixins say what an error in the game's own code comes from. */
    void translated(Path jar, Path output) {
        translated.put(jar, output);
    }

    /** Notes the mods the loading errors name when the game closes. */
    void watch(Map<Path, String> ids) {
        if (ids.isEmpty()) return;
        Map<Path, String> jars = new LinkedHashMap<>(ids);
        long begin = System.currentTimeMillis();
        Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> {
            StringWriter trace = new StringWriter();
            e.printStackTrace(new PrintWriter(trace));
            uncaught.add(trace.toString());
            if (before != null) before.uncaughtException(thread, e);
            else System.err.print("Exception in thread \"" + thread.getName() + "\" " + trace);
        });
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                java.util.function.Supplier<Map<Path, MixinParts>> parts = parts();
                Map<Path, String> failed = blamed(issues(), jars, parts);
                List<String> traces = new ArrayList<>(uncaught);
                traces.addAll(crashReports(dir.resolveSibling("crash-reports"), begin));
                if (failed.isEmpty()) for (String t : traces) blamedByTrace(t, jars, parts).forEach(failed::putIfAbsent);
                note(failed);
            } catch (IOException | RuntimeException | LinkageError e) {
                // the game is closing; the next start fails with the same message instead
            }
        }, "LegacyConnector-fabric-failed"));
    }

    /** The mixins of the translated jars, read once and only when an error needs them. */
    private java.util.function.Supplier<Map<Path, MixinParts>> parts() {
        Map<Path, MixinParts> read = new LinkedHashMap<>();
        return () -> {
            if (read.isEmpty()) for (var e : new LinkedHashMap<>(translated).entrySet()) read.put(e.getKey(), MixinParts.read(e.getValue()));
            return read;
        };
    }

    void note(List<String> issues, Map<Path, String> jars) throws IOException {
        note(blamed(issues, jars));
    }

    private void note(Map<Path, String> failed) throws IOException {
        if (failed.isEmpty()) return;
        Set<String> names = new HashSet<>();
        for (Path jar : failed.keySet()) names.add(identity(jar));
        List<String> out = new ArrayList<>();
        for (String l : lines(dir.resolve(FILE))) if (!names.contains(l.split("\t", 2)[0])) out.add(l);
        failed.forEach((jar, why) -> out.add(identity(jar) + "\t" + build + "\t" + (MISSING.matcher(why).find() ? installed : "-") + "\t" + why));
        Files.createDirectories(dir);
        Files.write(dir.resolve(FILE), out, StandardCharsets.UTF_8);
    }

    /** The jars the errors name, with the error in one line. */
    static Map<Path, String> blamed(List<String> issues, Map<Path, String> jars) {
        return blamed(issues, jars, Map::of);
    }

    /** {@code parts}: the content of the translated jars, asked for an id that is no installed jar's own (a mod nested in one). */
    static Map<Path, String> blamed(List<String> issues, Map<Path, String> jars, java.util.function.Supplier<Map<Path, MixinParts>> parts) {
        Map<Path, String> out = new LinkedHashMap<>();
        for (String issue : issues) {
            Set<String> files = new HashSet<>(), mods = new HashSet<>();
            for (Matcher m = JAR.matcher(issue); m.find(); ) files.add(m.group(1).split("\\$", 2)[0].replaceFirst("\\.jar$", ""));
            for (Matcher m = ID.matcher(issue); m.find(); ) for (int i = 1; i <= 3; i++) if (m.group(i) != null) mods.add(key(m.group(i)));
            jars.forEach((jar, id) -> {
                if (files.contains(jar.getFileName().toString().replaceFirst("\\.jar$", "")) || mods.contains(key(id))) out.putIfAbsent(jar, shortened(issue));
            });
            Set<String> own = new HashSet<>();
            for (String id : jars.values()) own.add(plain(id));
            for (String mod : mods) {
                Path outer = own.contains(plain(mod)) ? null : nesting(mod, jars, parts.get());
                if (outer != null) out.putIfAbsent(outer, shortened(issue));
            }
        }
        return out;
    }

    /**
     * The jars a crash's trace blames: those a mixin error names, else the one whose code the root cause comes from when that is an error of code that does
     * not fit the game. Any other crash blames nobody (a mod is often only on the way).
     */
    static Map<Path, String> blamedByTrace(String trace, Map<Path, String> jars) {
        return blamedByTrace(trace, jars, Map::of);
    }

    /**
     * With the content of the translated jars also: a mod nested in one of them, and such an error in the game's own code (its static initializer, a
     * merged method), which fits the game by itself: a mixin put the missing name there. The jar is blamed whose mixin of that class has the name in it, or,
     * when the error gives no name, the only jar with a mixin of that class.
     */
    static Map<Path, String> blamedByTrace(String trace, Map<Path, String> jars, java.util.function.Supplier<Map<Path, MixinParts>> parts) {
        Map<Path, String> out = new LinkedHashMap<>();
        List<String> lines = trace.lines().toList();
        String root = null, frame = null;
        Set<String> mods = new HashSet<>();
        String why = null;
        for (String line : lines) {
            if (line.startsWith("Caused by: ") || root == null && !line.isBlank() && !line.startsWith("\t")) {
                root = line;
                frame = null;
                Matcher m = MIXIN.matcher(line);
                if (m.find() && mods.add(plain(m.group(1)))) why = line;
            } else if (frame == null && root != null && line.strip().startsWith("at ")) frame = line;
        }
        if (mods.isEmpty() && root != null && frame != null && LINKAGE.matcher(root).find()) {
            Matcher merged = MERGED.matcher(frame), module = MODULE.matcher(frame);
            if (merged.find()) mods.add(plain(merged.group(1)));
            else if (module.find()) mods.add(plain(module.group(1)));
            why = root;
        }
        String reason = why == null ? "" : shortened(why.replaceFirst("^Caused by: ", ""));
        jars.forEach((jar, id) -> {
            if (!id.isEmpty() && mods.contains(plain(id))) out.put(jar, reason);
        });
        if (!out.isEmpty()) return out;
        for (String mod : mods) {
            Path outer = nesting(mod, jars, parts.get());
            if (outer != null) out.putIfAbsent(outer, reason);
        }
        Matcher place = frame == null ? null : PLACE.matcher(frame);
        if (!out.isEmpty() || root == null || place == null || !LINKAGE.matcher(root).find() || !place.find()) return out;
        String type = place.group(1).replace('.', '/'), name = null;
        Matcher lacks = LACKS.matcher(root);
        if (lacks.find()) for (int i = 1; i <= 3; i++) if (lacks.group(i) != null) name = lacks.group(i).replace('.', '/');
        Map<Path, String> mixins = new LinkedHashMap<>();
        for (var e : parts.get().entrySet()) {
            String mixin = jars.containsKey(e.getKey()) ? e.getValue().mixinOf(type, name) : null;
            if (mixin != null) mixins.put(e.getKey(), mixin);
        }
        if (mixins.isEmpty() || name == null && mixins.size() > 1) return out;
        var first = mixins.entrySet().iterator().next();
        out.put(first.getKey(), shortened(root.replaceFirst("^Caused by: ", "")) + ", from its mixin " + first.getValue().replace('/', '.'));
        return out;
    }

    /** The first jar with a mod of that id nested in it. */
    private static Path nesting(String mod, Map<Path, String> jars, Map<Path, MixinParts> parts) {
        for (var e : parts.entrySet()) {
            if (jars.containsKey(e.getKey()) && e.getValue().ids().stream().anyMatch(id -> plain(id).equals(plain(mod)))) return e.getKey();
        }
        return null;
    }

    /** The traces at the head of the crash reports written since then. */
    static List<String> crashReports(Path folder, long since) throws IOException {
        if (!Files.isDirectory(folder)) return List.of();
        List<String> out = new ArrayList<>();
        try (var files = Files.newDirectoryStream(folder, "crash-*.txt")) {
            for (Path f : files) {
                if (Files.getLastModifiedTime(f).toMillis() < since) continue;
                String text = String.join("\n", lines(f));
                int head = text.indexOf("\nDescription:"), at = head < 0 ? -1 : text.indexOf("\n\n", head), end = text.indexOf("\nA detailed walkthrough");
                if (at >= 0) out.add(text.substring(at + 2, end > at + 2 ? end : text.length()));
            }
        }
        return out;
    }

    /** An id without the characters that differ between a mod's id, its module and the names Mixin builds from it. */
    private static String plain(String id) {
        return id.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /** The errors FML shows, each with the messages of its causes, the last cause at the end. */
    private static List<String> issues() {
        List<String> out = new ArrayList<>();
        for (ModLoadingIssue i : ModLoader.getLoadingErrors()) {
            StringBuilder sb = new StringBuilder(i.translationKey());
            for (Object a : i.translationArgs()) if (!(a instanceof Throwable)) sb.append('\n').append(a);
            Throwable t = i.cause();
            for (int depth = 0; t != null && depth < 16; depth++, t = t.getCause()) sb.append('\n').append(t);
            out.add(sb.toString());
        }
        return out;
    }

    private static String shortened(String issue) {
        String text = issue.replaceAll("\u00a7.", "").strip();
        int mixins = text.indexOf("has failing mixins");
        String last = mixins >= 0 ? text.substring(mixins) : text.substring(text.lastIndexOf('\n') + 1);
        last = last.replaceAll("[\\s\\p{Cntrl}]+", " ").strip();
        return last.length() > 200 ? last.substring(0, 200) + "..." : last;
    }

    private static String identity(Path jar) {
        try {
            return jar.getFileName().toString().replaceAll("\\p{Cntrl}", "?") + "|" + Files.size(jar) + "|" + Files.getLastModifiedTime(jar).toMillis();
        } catch (IOException e) {
            return jar.getFileName() + "|?";
        }
    }

    private static String key(String id) {
        return id.replace('-', '_');
    }

    private static List<String> lines(Path file) {
        try {
            return Files.isRegularFile(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : List.of();
        } catch (IOException e) {
            return List.of();
        }
    }
}
