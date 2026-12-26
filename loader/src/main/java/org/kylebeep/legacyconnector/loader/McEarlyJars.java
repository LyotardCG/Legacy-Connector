package org.kylebeep.legacyconnector.loader;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.1 and 1.0.0 (ModLoader / ModLoaderMP / early Forge) jars, see {@code docs/wiki/Legacy-1.0-1.1-Estimate.md}. The same route as 1.2.5 ({@link Mc125Jars}): the jar names
 * the game by the obfuscation of its own release (re-randomized with every release), the share of its member references that resolve in
 * {@code detect/notch-<version>.txt.gz} (client and server, {@code tools/gen_notch_early.py}) recognises it, {@code transform.Notch125To147} renames it to 1.4.7's names with the join
 * table of that version (the 1.0 server names are 1.0.1's: the server was re-released with another obfuscation right after 1.0.0) ({@code :loader:genMappings11} / {@code genMappings10}), and it is hosted as 1.4.7 from there on. One class for both releases: an {@link Era} holds what differs.
 */
public final class McEarlyJars {
    /** One early release: its source version, the folder of {@code mods/}, the detection table and the toggle. */
    public enum Era {
        V1_1(LegacyVersion.V1_1, "1.1", "legacyconnector/detect/notch-1.1.txt.gz", "versions.minecraft11", LoaderFlags.MC11),
        V1_0(LegacyVersion.V1_0, "1.0", "legacyconnector/detect/notch-1.0.0.txt.gz", "versions.minecraft10", LoaderFlags.MC10);

        public final LegacyVersion version;
        public final String folder;
        final String resource;
        public final String configKey;
        final LoaderFlags flag;
        volatile boolean configured = true;
        private volatile Mc125Jars.Side[] sides;

        Era(LegacyVersion version, String folder, String resource, String configKey, LoaderFlags flag) {
            this.version = version;
            this.folder = folder;
            this.resource = resource;
            this.configKey = configKey;
            this.flag = flag;
        }

        /** Marker of a hosted mod of this release in the report. */
        public String experimentalNote() {
            return "alpha (Minecraft " + folder + "): linked members may still be empty placeholders, expect a mod that loads and then does little";
        }

        /** How to turn the release back on. */
        public String howToEnable() {
            return "Minecraft " + folder + " support is switched off: set " + configKey + "=true in config/legacyconnector.properties";
        }

        /** THE question "is Minecraft 1.1 / 1.0 hosting on": system property when set, else the config key; default true. */
        public boolean enabled() {
            String prop = flag.get();
            if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
            return configured;
        }

        private Mc125Jars.Side[] sides() {
            Mc125Jars.Side[] s = sides;
            if (s != null) return s;
            synchronized (this) {
                if (sides != null) return sides;
                Mc125Jars.Side client = new Mc125Jars.Side(), server = new Mc125Jars.Side();
                try (InputStream raw = McEarlyJars.class.getClassLoader().getResourceAsStream(resource)) {
                    if (raw != null) {
                        BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(raw), StandardCharsets.UTF_8));
                        for (String line = r.readLine(); line != null; line = r.readLine()) {
                            String[] p = line.split("\t");
                            if (p.length < 3) continue;
                            Mc125Jars.Side side = p[0].equals("c") ? client : server;
                            if (p[1].equals("C")) side.classes.add(p[2]);
                            else if (p.length >= 5) {
                                side.members.add(p[2] + "." + p[3] + " " + p[4]);
                                side.loose.add(p[3] + " " + p[4]);
                            }
                        }
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("Corrupt " + resource, e);
                }
                sides = new Mc125Jars.Side[] {client, server};
                return sides;
            }
        }
    }

    /** Fewer obfuscated member references than this say nothing about the version. */
    static final int MIN_REFS = Mc125Jars.MIN_REFS;
    /** Share of the obfuscated member references that must resolve in the release's names. */
    static final double MIN_SHARE = 0.6;

    /** Jars found to be 1.1 / 1.0 and not hosted, with the reason (taken once by the locator). */
    private static final Map<java.nio.file.Path, Unsupported> UNSUPPORTED = new ConcurrentHashMap<>();

    private McEarlyJars() {}

    /** Reads both toggles from the layer's config; called once per startup by the locator. */
    public static void configure(java.util.Properties config) {
        for (Era e : Era.values()) {
            String v = config.getProperty(e.configKey);
            e.configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
        }
        LoaderFlags.MC125_ACTIVE.clear();
    }

    /** A jar of a release that is not hosted (switched off, or this build has no name table): reported, never mis-hosted. */
    public record Unsupported(Era era, String evidence) {}

    public static Unsupported takeUnsupported(java.nio.file.Path path) {
        return UNSUPPORTED.remove(path);
    }

    static void record(java.nio.file.Path path, Era era, String evidence) {
        UNSUPPORTED.put(path, new Unsupported(era, evidence));
    }

    /** The line the compatibility report shows for such a jar. */
    public static String reportLine(Era era, String fileName, String evidence) {
        if (evidence.contains("name table")) return fileName + ": Minecraft " + era.folder + " (not supported in this build, which has no " + era.folder + " name table; use a release or nightly build): " + evidence + "; not loaded";
        return fileName + ": Minecraft " + era.folder + " (" + (era.enabled() ? "not supported" : "support is switched off") + "): " + evidence + "; not loaded" + (era.enabled() ? "" : " (" + era.howToEnable() + ")");
    }

    /** {share, side} of the jar against one release: the share of its obfuscated member references that resolve in the names of the better-fitting side, {-1, 0} when it cannot be told. */
    static double[] measure(Era era, ZipFile zip) {
        return measure(era, zip, MIN_REFS);
    }

    private static double[] measure(Era era, ZipFile zip, int minRefs) {
        Mc125Jars.Side[] s = era.sides();
        if (s[0].members.isEmpty()) return new double[] {-1, 0}; // table missing from this build
        Set<String> own = new HashSet<>();
        Enumeration<? extends ZipEntry> en = zip.entries();
        while (en.hasMoreElements()) {
            String n = en.nextElement().getName();
            if (n.endsWith(".class")) own.add(n.substring(0, n.length() - 6));
        }
        int[] hits = new int[2];
        int[] total = {0};
        en = zip.entries();
        while (en.hasMoreElements()) {
            ZipEntry entry = en.nextElement();
            if (entry.isDirectory() || !entry.getName().endsWith(".class")) continue;
            try (InputStream in = zip.getInputStream(entry)) {
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String mname, String mdesc, boolean itf) {
                                count(owner, mname, mdesc);
                            }

                            @Override
                            public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
                                count(owner, fname, fdesc);
                            }

                            private void count(String owner, String mname, String mdesc) {
                                if (owner.indexOf('/') >= 0 || own.contains(owner) || mname.length() > 3 || mname.startsWith("<")) return;
                                total[0]++;
                                String key = owner + "." + mname + " " + mdesc;
                                for (int i = 0; i < 2; i++) {
                                    // a member inherited from a superclass is named through the receiver's class
                                    if (s[i].members.contains(key) || (s[i].classes.contains(owner) && s[i].loose.contains(mname + " " + mdesc))) hits[i]++;
                                }
                            }
                        };
                    }
                }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            } catch (IOException | RuntimeException e) {
                // an unreadable class does not count
            }
        }
        if (total[0] < minRefs) return new double[] {-1, 0};
        return new double[] {Math.max(hits[0], hits[1]) / (double) total[0], hits[1] > hits[0] ? 1 : 0};
    }

    /**
     * The report line for an archive in {@code mods/1.0}, {@code 1.1}, {@code 1.2.5} or {@code 1.3.2} that holds classes and no mod the layer can load: a jar mod of the time that was copied
     * into minecraft.jar (it replaces game classes, which are counted), or a library. Null elsewhere and for an archive without classes.
     */
    static String jarModLine(java.nio.file.Path archive, String folderName) {
        LegacyVersion release = null;
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_0, LegacyVersion.V1_1, LegacyVersion.V1_2_5, LegacyVersion.V1_3_2}) if (v.id().equals(folderName)) release = v;
        if (release == null) return null;
        org.kylebeep.legacyconnector.loader.transform.Notch125To147.Table[] tables = org.kylebeep.legacyconnector.loader.transform.Notch125To147.fromResource(release);
        int classes = 0;
        List<String> replaced = new ArrayList<>();
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (!n.endsWith(".class")) continue;
                classes++;
                String cls = n.substring(0, n.length() - 6);
                if (tables != null && (tables[0].hasClass(cls) || tables[1].hasClass(cls))) replaced.add(cls);
            }
        } catch (IOException e) {
            return null; // unreadable archives have a line of their own
        }
        if (classes == 0) return null;
        java.util.Collections.sort(replaced);
        return archive.getFileName() + ": no ModLoader or Forge mod in it, so nothing is loaded from it"
                + (replaced.isEmpty() ? " (a library, or a program of its own)"
                : ". It is a jar mod, made to be copied into minecraft.jar: it replaces " + replaced.size() + " of Minecraft " + release.id() + "'s own classes ("
                        + String.join(", ", replaced.subList(0, Math.min(6, replaced.size()))) + (replaced.size() > 6 ? ", ..." : "") + "), which the layer cannot apply");
    }

    /** The release a jar in a version folder is taken as, or null. */
    public static Era ofFolder(String folderName) {
        for (Era e : Era.values()) if (e.folder.equals(folderName)) return e;
        return null;
    }

    /**
     * Whether a jar in the folder of {@code release} (1.0, 1.1, 1.2.5 or 1.3.2) plainly belongs to another one: fewer than {@link #MIN_SHARE} of its obfuscated references resolve in the
     * folder's release, and it fits Beta 1.7.3 or another of the four (nearly) fully. A jar that fits Beta (nearly) fully and the folder's release clearly less is misfiled as well
     * (a module of a Beta mod whose few names exist in 1.0 by chance at 65%, while the mod's other modules do not reach 60%). Hosting it by the folder would rename every game class to a wrong one. A jar that fits no release well
     * (a build for a neighbouring one) stays with the folder, the user's word.
     */
    static boolean misfiled(ZipFile zip, LegacyVersion release) {
        double own = share(zip, release);
        if (own < 0 || own >= FULL_SHARE) return false;
        // Beta 1.7.3's names are the same short letters: a jar that fits Beta fully and the folder only by such chance hits is a Beta jar
        double beta = BetaJars.betaShare(zip);
        if (beta >= FULL_SHARE && beta >= own + 0.15) return true;
        if (own >= MIN_SHARE) return false;
        if (Mc125Jars.fitsBeta(zip)) return true;
        for (LegacyVersion other : new LegacyVersion[] {LegacyVersion.V1_0, LegacyVersion.V1_1, LegacyVersion.V1_2_5, LegacyVersion.V1_3_2}) {
            if (other != release && share(zip, other) >= FULL_SHARE) return true;
        }
        return false;
    }

    private static double share(ZipFile zip, LegacyVersion release) {
        return switch (release) {
            case V1_0 -> measure(Era.V1_0, zip)[0];
            case V1_1 -> measure(Era.V1_1, zip)[0];
            case V1_2_5 -> Mc125Jars.score(zip);
            default -> Mc132Jars.score(zip);
        };
    }

    /** What {@link #detect} found: the release, the evidence text and the side ('c' or 's'). */
    public record Found(Era era, String evidence, char side) {}

    /** From this share on a release fits (nearly) completely, and the better of two such fits wins without a margin. */
    static final double FULL_SHARE = 0.9;

    /** {@link #detect(ZipFile, Supplier, boolean)} for a jar outside {@code mods/1.2.5/}. */
    static Found detect(ZipFile zip, Supplier<double[]> others) {
        return detect(zip, others, false);
    }

    /**
     * The release whose names the jar fits, or null: at least {@link #MIN_SHARE} of its obfuscated member references, better than the other release, 1.2.5 and 1.3.2 (which are measured
     * the same way: any lead counts for a fit of {@link #FULL_SHARE}, else a clear one) and clearly better than the 1.4.7+ tables. A small mod uses few names, and many of them exist in the
     * neighbouring releases too (a 1.1 mod of 30 references resolves at 100% in 1.1 and at 85% in 1.2.5), so a fixed margin alone would hand it to the wrong release.
     * {@code others} are the scores of the 1.4.7, 1.5.2 and 1.6.4 tables ({@code NotchFingerprint.scores}) or null; {@code in125Folder}: the jar lies in {@code mods/1.2.5/}, which only a
     * clear lead overrules.
     */
    static Found detect(ZipFile zip, Supplier<double[]> others, boolean in125Folder) {
        Era best = null;
        double bestShare = -1, runnerUp = -1;
        char side = 'c';
        for (Era e : Era.values()) {
            double[] m = measure(e, zip);
            if (m[0] > bestShare) {
                runnerUp = Math.max(runnerUp, bestShare);
                bestShare = m[0];
                best = e;
                side = m[1] == 1 ? 's' : 'c';
            } else {
                runnerUp = Math.max(runnerUp, m[0]);
            }
        }
        if (best == null || bestShare < MIN_SHARE) return in125Folder ? null : byForgeApi(zip, others);
        // names both releases share map to the same official names, so for a jar that fits both (nearly) fully either table does (a folder decides otherwise)
        boolean tie = runnerUp + 0.1 >= bestShare, full = bestShare >= FULL_SHARE;
        if (tie && !full) return null;
        if (Mc125Jars.fitsBeta(zip)) return null;
        for (double share : new double[] {Mc125Jars.score(zip), Mc132Jars.score(zip)}) {
            if (full && !in125Folder ? share >= bestShare : share + 0.15 >= bestShare) return null;
        }
        if (othersFit(others, bestShare)) return null;
        return new Found(best, "obfuscated names match Minecraft " + best.folder + " (" + Math.round(bestShare * 100) + "% of the member references" + (tie ? ", the 1.0 and 1.1 names nearly agree for this jar" : "") + ")", side);
    }

    private static boolean othersFit(Supplier<double[]> others, double share) {
        double[] o = others.get();
        if (o != null) for (double x : o) if (x + 0.15 >= share) return true;
        return false;
    }

    /**
     * A mod on the pre-1.3 Forge API or ModLoaderMP that names the game too rarely, or only partly, for the fingerprint alone (the add-on modules of a big mod: three classes that call the
     * core). The API says "1.2.5 or older"; the few names it does use say which: all of a handful, or a clear lead of a partial fit. Without such a sign 1.2.5 keeps the jar.
     */
    private static Found byForgeApi(ZipFile zip, Supplier<double[]> others) {
        Era best = null;
        double bestShare = -1;
        char side = 'c';
        boolean few = true;
        for (Era e : Era.values()) {
            double[] m = measure(e, zip, 1);
            if (measure(e, zip)[0] >= 0) few = false;
            if (m[0] > bestShare) {
                bestShare = m[0];
                best = e;
                side = m[1] == 1 ? 's' : 'c';
            }
        }
        double share125 = Mc125Jars.measureFew(zip)[0];
        if (best == null || (few ? bestShare < FULL_SHARE || share125 >= bestShare : bestShare < NEAR_SHARE || share125 + 0.15 >= bestShare)) return null;
        if (!Mc125Jars.usesPre13Forge(zip) || Mc125Jars.fitsBeta(zip) || !few && othersFit(others, bestShare)) return null;
        return new Found(best, "references the pre-1.3 Forge API (forge/*, ModLoaderMP), and its game names fit Minecraft " + best.folder + " best (" + Math.round(bestShare * 100) + "% of the member references)", side);
    }

    /** Share of the member references that must resolve in a release's names for a jar of a neighbouring build (release candidates: the obfuscation changes a little). */
    static final double NEAR_SHARE = 0.25;

    /**
     * Evidence when the jar names the game by an obfuscation that is close to 1.1's or 1.0.0's without being it (a build for a 1.0 release candidate): between
     * {@link #NEAR_SHARE} and {@link #MIN_SHARE} of the references resolve in one release, clearly better than in 1.2.5, 1.3.2 and the 1.4.7 and later tables. Without it such a jar would be
     * hosted as a bare 1.4.7 ModLoader jar and fail at link time or misbehave. Null otherwise.
     */
    static Found detectNear(ZipFile zip, Supplier<double[]> others) {
        Era best = null;
        double bestShare = -1;
        for (Era e : Era.values()) {
            double[] m = measure(e, zip);
            if (m[0] > bestShare) {
                bestShare = m[0];
                best = e;
            }
        }
        if (best == null || bestShare < NEAR_SHARE || bestShare >= MIN_SHARE) return null;
        if (Mc125Jars.fitsBeta(zip) || Mc125Jars.score(zip) + 0.15 >= bestShare || Mc132Jars.score(zip) + 0.15 >= bestShare) return null;
        double[] o = others.get();
        if (o != null) for (double x : o) if (x + 0.2 >= bestShare) return null;
        return new Found(best, "obfuscated names resemble Minecraft " + best.folder + " only partly (" + Math.round(bestShare * 100) + "% of the member references), so the jar is for another build of the 1.0/1.1 era (a release candidate)", sideOf(best, zip));
    }

    /** The side ('c' or 's') whose names the jar fits better in the given release. */
    static char sideOf(Era era, ZipFile zip) {
        return measure(era, zip)[1] == 1 ? 's' : 'c';
    }
}
