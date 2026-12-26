package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.kylebeep.legacyconnector.loader.meta.ModMetadataGenerator;
import org.kylebeep.legacyconnector.loader.transform.LegacyJarTransformer;
import org.kylebeep.legacyconnector.loader.transform.NativeClasses1201;
import org.kylebeep.legacyconnector.loader.transform.PeerClasses;
import org.kylebeep.legacyconnector.loader.transform.RuntimeProviders1201;
import org.kylebeep.legacyconnector.loader.transform.TranslationDeps;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What this launch answers to the questions in the dependency files of cached 1.20.1 translations ({@link TranslationDeps}), without scanning the jars. A
 * cached translation is used again when every answer is the recorded one, so an answer has to hold everything the translation could have seen:
 * <ul>
 * <li>{@code peer} (a class of another jar): the jars that hold the name, in the order of the set, each by its content, source version and dropped
 *     classes, which is all a scan reads of a jar. Where several hold it, also the count {@link PeerClasses} picks one of them by. What the scan asked
 *     the native mods is recorded with it ({@code ClassInfo.asked}). A jar that could not be read is part of every answer about the jars.</li>
 * <li>{@code mixin-adds} (what the other jars' mixins add to a class): asked per member: every mixin class that adds it there; where several jars hold the mixin class, its
 *     {@code peer} answer too, which says whose copy counts.</li>
 * <li>{@code native-info}, {@code native-declared}: supertypes, members and their access of the native class, all that {@code NativeClasses1201.Info} holds;
 *     {@code native-overwrites}: the whole list for the class; the other {@code native-} kinds, {@code loaded-mod}, {@code hosted-version},
 *     {@code runtime-provider} and {@code runtime-shell}: the value the translation got, itself.</li>
 * <li>{@code native-assets}: the asset paths of the native build.</li>
 * </ul>
 * What a translation reads without asking is in its cache key: its own jar, the loader build, the shim index, the side, the bridges, the id and side by side
 * plans, the library fallbacks, the user's aliases and the switches.
 */
public final class SetAnswers1201 implements TranslationDeps.Answers {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");

    /** The digest of a file's content. */
    public interface Digest {
        byte[] of(Path file) throws IOException;
    }

    private interface Facts {
        List<String> of(LegacyJar jar) throws IOException;
    }

    private final LegacyJarTransformer transformer;
    private final Supplier<List<LegacyJar>> jars;
    private final Digest digest;
    private final Path cache;
    private final String build;
    private final Runnable heartbeat;
    private final int threads;
    private Map<String, String> peers;
    private Map<String, Map<String, List<Set<String>>>> mixins;
    /** The jars that could not be read, per kind of reading, with their stamps: part of every answer that needed it, as what they hold is not known. */
    private final Map<String, java.util.TreeSet<String>> unreadable = new HashMap<>();
    private RuntimeProviders1201.Index providers;

    /**
     * @param jars  the 1.20.1 jars whose classes are the peers of the set, in the order they are scanned (asked at the first question)
     * @param cache the translation cache; what is read from a jar's code is kept in folders of it, by the jar's digest and {@code build}
     */
    public SetAnswers1201(LegacyJarTransformer transformer, Supplier<List<LegacyJar>> jars, Digest digest, Path cache, String build, Runnable heartbeat) {
        // half the translation threads: those wait for the first answer, but each still holds the classes of its jar
        this(transformer, jars, digest, cache, build, heartbeat, Math.max(1, TranslationPool.defaultThreads(Integer.MAX_VALUE) / 2));
    }

    SetAnswers1201(LegacyJarTransformer transformer, Supplier<List<LegacyJar>> jars, Digest digest, Path cache, String build, Runnable heartbeat, int threads) {
        this.transformer = transformer;
        this.jars = jars;
        this.digest = digest;
        this.cache = cache;
        this.build = Integer.toHexString(build.hashCode());
        this.heartbeat = heartbeat;
        this.threads = threads;
    }

    /** What every 1.20.1 translation reads without asking, besides the loader build, the shim index and the switches ({@code LegacyModLocator.cacheDigest}). */
    public static Map<String, String> launchKey(List<LibraryBridges.Bridge> bridges, String side) {
        Map<String, String> parts = new java.util.LinkedHashMap<>();
        parts.put("bridges", bridges.toString());
        parts.put("side", side);
        parts.put("fmlIds", new java.util.TreeMap<>(LegacyModDecl.fmlIds()).toString());
        parts.put("sideBySide", SideBySide.current().fingerprint());
        parts.put("fallbackLibs", org.kylebeep.legacyconnector.loader.transform.Mc1201Tables.fallbackRootsKey());
        parts.put("aliases", LibraryBridges.aliasKey());
        return parts;
    }

    @Override
    public String answer(String kind, String question) {
        return switch (kind) {
            case "peer" -> peer(question) + unread(NAMES);
            case "mixin-adds" -> mixinAdds(question) + unread(NAMES) + unread(MIXINS);
            default -> launch(kind, question);
        };
    }

    /** The answers that are not about the jars of the set; an unknown kind throws (the dependency file is not trusted then). */
    public static String launch(String kind, String question) {
        return switch (kind) {
            case "loaded-mod" -> String.valueOf(ModMetadataGenerator.loadedAnswer(question));
            case "hosted-version" -> ModMetadataGenerator.hostedVersionAnswer(question);
            case "native-modid" -> String.valueOf(LibraryBridges.installedModernIds().contains(question));
            case "native-assets" -> LibraryBridges.nativeAssetsAnswer(question);
            case "runtime-provider" -> RuntimeProviders1201.answer(question);
            case "runtime-shell" -> RuntimeProviders1201.shellAnswer(question);
            default -> NativeClasses1201.answer(kind, question);
        };
    }

    private static final String NAMES = "class names", MIXINS = "mixin-facts";

    private synchronized String unread(String what) {
        Set<String> stamps = unreadable.get(what);
        return stamps == null ? "" : " unread " + stamps;
    }

    private synchronized String peer(String name) {
        if (peers == null) peers = apart(this::peerIndex);
        return peers.getOrDefault(name, "-");
    }

    private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> false);

    /**
     * Builds an index on a thread of its own. The first question comes from inside the translation of some jar, whose thread carries that jar's recorder and
     * its view of the set ({@code Datagen1201}): read there, the other jars' facts depended on which jar asked first, and it on their questions.
     */
    private static <T> T apart(Supplier<T> build) {
        java.util.concurrent.FutureTask<T> task = new java.util.concurrent.FutureTask<>(() -> {
            BUILDING.set(true); // the asking thread waits with this object's lock
            return build.get();
        });
        Thread thread = new Thread(task, "Legacy Connector 1.20.1 index");
        thread.setDaemon(true);
        thread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
        thread.start();
        boolean interrupted = false;
        try {
            while (true) {
                try {
                    return task.get();
                } catch (InterruptedException e) {
                    interrupted = true;
                } catch (java.util.concurrent.ExecutionException e) {
                    throw new IllegalStateException(e.getCause());
                }
            }
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    private Map<String, String> peerIndex() {
        Map<String, List<String>> by = new HashMap<>();
        for (LegacyJar jar : jars.get()) {
            try {
                String stamp = stamp(jar);
                Set<String> names = transformer.peerNames1201(jar);
                Map<String, Integer> perRoot = new HashMap<>();
                for (String n : names) perRoot.merge(PeerClasses.root(n), 1, Integer::sum);
                for (String n : names) by.computeIfAbsent(n, k -> new ArrayList<>(1)).add(stamp + ":" + perRoot.get(PeerClasses.root(n)));
            } catch (IOException | RuntimeException e) {
                unread(jar, NAMES, e);
            }
        }
        Map<String, String> out = new HashMap<>();
        // the count matters only where there is a choice: another class more in the one jar that has the name changes its stamp already
        by.forEach((k, v) -> out.put(k, v.size() == 1 ? v.get(0).substring(0, v.get(0).lastIndexOf(':')) : String.join(",", v)));
        return out;
    }

    private void unread(LegacyJar jar, String what, Exception e) {
        LOG.warn("Legacy Connector: could not read the {} of {}: {}", what, jar.fileName(), e.toString());
        String stamp;
        try {
            stamp = stamp(jar);
        } catch (IOException | RuntimeException again) {
            stamp = "?";
        }
        unreadable.computeIfAbsent(what, k -> new java.util.TreeSet<>()).add(jar.fileName() + " " + stamp);
    }

    /** The mixin classes that add the member of the question ({@link PeerMixins#question}) to its class. */
    private synchronized String mixinAdds(String question) {
        int at = question.indexOf(' ');
        String target = at < 0 ? question : question.substring(0, at), member = at < 0 ? null : question.substring(at + 1);
        List<String> out = new ArrayList<>();
        mixinIndex().getOrDefault(target, Map.of()).forEach((mixin, copies) -> {
            if (member == null || copies.stream().anyMatch(c -> c.contains(member))) out.add(mixin + choice(peer(mixin)));
        });
        String answer = String.join(",", out);
        return answer.isEmpty() ? "-" : answer.length() > 200 ? TranslationDeps.digest(answer) : answer;
    }

    /** Target class to the mixin classes on it, each with what its copies in the jars of the set add. */
    private Map<String, Map<String, List<Set<String>>>> mixinIndex() {
        if (mixins == null) {
            Map<String, Map<String, List<Set<String>>>> by = new HashMap<>();
            for (List<String> facts : apart(() -> facts(MIXINS, transformer::mixinFacts1201))) {
                for (String line : facts) {
                    String[] f = line.split("\t");
                    by.computeIfAbsent(f[1], k -> new java.util.TreeMap<>()).computeIfAbsent(f[0], k -> new ArrayList<>(1)).add(Set.of(f[2].split(",")));
                }
            }
            mixins = by;
        }
        return mixins;
    }

    /** Which of several jars' copies of a class counts: their {@code peer} answer; nothing to add where one jar has it. */
    public static String choice(String peerAnswer) {
        return peerAnswer.indexOf(',') < 0 ? "" : "@" + peerAnswer;
    }

    /** The data generation classes the set's run-time code builds, from every jar's facts (for {@link RuntimeProviders1201#setIndex}). */
    public RuntimeProviders1201.Index runtimeProviders() {
        return BUILDING.get() ? null : providerIndex();
    }

    private synchronized RuntimeProviders1201.Index providerIndex() {
        if (providers == null) {
            List<List<String>> all = apart(() -> facts("runtime-providers", transformer::runtimeProviderFacts1201));
            Set<String> kept = RuntimeProviders1201.closure(all);
            if (!kept.isEmpty()) LOG.info("Legacy Connector: {} data generation class(es) are built at run time (with their super classes) and keep their code", kept.size());
            providers = new RuntimeProviders1201.Index(kept, RuntimeProviders1201.candidates(all));
        }
        return providers;
    }

    private static final String ASKED = "?";

    /** The facts of an earlier launch, or null when there are none or a question the scan asked has another answer now. */
    private static List<String> kept(Path file) throws IOException {
        if (!Files.isRegularFile(file)) return null;
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (String line : lines) {
            if (!line.startsWith(ASKED)) continue;
            String[] f = line.substring(ASKED.length()).split("\t", -1);
            if (f.length != 3 || !f[2].equals(TranslationDeps.clean(launch(f[0], f[1])))) return null;
        }
        return lines;
    }

    /** A jar as a scan sees it. */
    private String stamp(LegacyJar jar) throws IOException {
        return HexFormat.of().formatHex(digest.of(jar.existing()), 0, 12) + (jar.sourceVersion == null ? "" : "/" + jar.sourceVersion.id())
                + (jar.droppedClasses.isEmpty() ? "" : "/" + TranslationDeps.digest(jar.droppedClasses.toString()));
    }

    /**
     * What {@code read} says about each jar, read from its code once and then from {@code cache/<folder>/}. The jars are read on several threads, each with
     * the recorder of its own jar; the results and the jars that could not be read are taken in the order of the set, so the answer is that of one thread.
     */
    private List<List<String>> facts(String folder, Facts read) {
        Path dir = cache.resolve(folder);
        List<LegacyJar> set = jars.get();
        List<List<String>> all = new ArrayList<>();
        Map<Path, Future<List<String>>> reading = new LinkedHashMap<>(); // two jars with one content share a file: read once
        AtomicInteger scanned = new AtomicInteger();
        long start = System.nanoTime();
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        int count = Math.max(1, Math.min(threads, set.size()));
        ExecutorService pool = Executors.newFixedThreadPool(count, r -> {
            Thread t = new Thread(() -> {
                BUILDING.set(true);
                r.run();
            }, "Legacy Connector 1.20.1 facts");
            t.setDaemon(true);
            t.setContextClassLoader(loader);
            return t;
        });
        try {
            Map<LegacyJar, Path> files = new IdentityHashMap<>();
            Map<LegacyJar, Exception> unstamped = new IdentityHashMap<>();
            for (LegacyJar jar : set) {
                try {
                    Path file = dir.resolve(TranslationDeps.digest(stamp(jar)) + "-" + build + ".txt");
                    files.put(jar, file);
                    reading.computeIfAbsent(file, f -> pool.submit(() -> factsOf(jar, f, read, scanned)));
                } catch (IOException | RuntimeException e) {
                    unstamped.put(jar, e);
                }
            }
            for (LegacyJar jar : set) {
                Path file = files.get(jar);
                if (file == null) unread(jar, folder, unstamped.get(jar));
                else {
                    try {
                        all.add(reading.get(file).get());
                    } catch (ExecutionException e) {
                        if (e.getCause() instanceof Error error) throw error;
                        unread(jar, folder, (Exception) e.getCause());
                    }
                }
            }
        } catch (InterruptedException e) {
            throw new IllegalStateException(e); // nobody interrupts the thread of apart()
        } finally {
            pool.shutdownNow();
        }
        if (scanned.get() > 0) {
            LOG.info("Legacy Connector: read the {} of {} jar(s) in {} ms on {} thread(s)", folder, scanned.get(), (System.nanoTime() - start) / 1_000_000, count);
        }
        try (Stream<Path> files = Files.isDirectory(dir) ? Files.list(dir) : Stream.empty()) {
            for (Path p : files.toList()) if (!reading.containsKey(p)) Files.deleteIfExists(p);
        } catch (IOException e) {
            LOG.debug("Legacy Connector: could not prune {}", dir, e);
        }
        return all;
    }

    private List<String> factsOf(LegacyJar jar, Path file, Facts read, AtomicInteger scanned) throws Exception {
        List<String> facts = kept(file);
        if (facts == null) {
            heartbeat.run();
            scanned.incrementAndGet();
            // the native mods decide which nested jars a scan counts: what it asked them is kept with the facts
            TranslationDeps asked = new TranslationDeps(null);
            facts = new ArrayList<>(asked.during(() -> read.of(jar)));
            for (var e : asked.answers().entrySet()) facts.add(ASKED + e.getKey() + "\t" + e.getValue());
            Files.createDirectories(file.getParent());
            Path tmp = Files.createTempFile(file.getParent(), "facts", ".tmp");
            Files.write(tmp, facts, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        return facts.stream().filter(l -> !l.startsWith(ASKED)).toList();
    }
}
