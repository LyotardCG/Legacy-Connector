package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylebeep.legacyconnector.loader.mapping.SrgMojangTable;

/**
 * The Minecraft version a Forge 1.17 to 1.20.1 jar was compiled against, read from the SRG member ids ({@code m_118983_}) in its classes: such a jar can
 * only name ids its own version's table has. The per-version detectors ({@link Mc1171Jars}, {@link Mc1182Jars}, {@link Mc1192Jars}) go by the metadata
 * first, and many jars declare nothing usable ({@code loaderVersion="[20,)"}, no {@code minecraft} dependency) or a left-over of another version; the
 * inspector asks this class last, and it changes their answer only when
 * <ul>
 *   <li>the chosen version's table lacks ids the jar uses and another version's table has them all: two ids, or one of at least
 *       {@link Mc1182Jars#SOLE_ID_CONTEXT} (one alone may be a name in a string) unless the file name names the chosen version, or</li>
 *   <li>the Forge or loader bound is above every release of the chosen version, and another version's table has them all, or</li>
 *   <li>the tables of both have them all, the metadata and the classes allow both, and the file name or else the folder ({@code mods/1.17.1/}) names the
 *       other one, or</li>
 *   <li>no table has them all (code for several versions) and no range is declared: the file name, or else the folder, names a version that has nine
 *       tenths of them.</li>
 * </ul>
 * Several versions that have all ids: the ones the declared range allows, then the ones the classes allow (what a version added or removed, the markers of
 * the detectors), then the file name, the folder, the data pack format, a release without patch number in the file name, the newest. The file name goes
 * before the folder because {@code legacy.autoSortMods} moved the jar there by an earlier guess of this layer.
 */
final class SrgIdVersion {
    private SrgIdVersion() {}

    /** The versions whose jars carry {@code m_}/{@code f_} ids and have a table here, newest first, with the highest Forge major of each. */
    private static final List<LegacyVersion> VERSIONS = List.of(LegacyVersion.V1_20_1, LegacyVersion.V1_19_2, LegacyVersion.V1_18_2, LegacyVersion.V1_17_1);

    /** The answer: a version of {@link #VERSIONS} other than the one asked about, and the report text. */
    record Found(LegacyVersion version, String evidence) {}

    private static int newestForge(LegacyVersion v) {
        return switch (v) {
            case V1_17_1 -> 37;
            case V1_18_2 -> 40;
            case V1_19_2 -> 43;
            default -> 47;
        };
    }

    private static int[][] releases(LegacyVersion v) {
        return switch (v) {
            case V1_17_1 -> new int[][] {{1, 17, 1}, {1, 17, 0}};
            case V1_18_2 -> new int[][] {{1, 18, 2}, {1, 18, 1}, {1, 18, 0}};
            case V1_19_2 -> new int[][] {{1, 19, 2}, {1, 19, 1}, {1, 19, 0}};
            default -> new int[][] {{1, 20, 1}, {1, 20, 0}};
        };
    }

    private static boolean enabled(LegacyVersion v) {
        return switch (v) {
            case V1_17_1 -> Mc1171Jars.enabled();
            case V1_18_2 -> Mc1182Jars.enabled();
            case V1_19_2 -> Mc1192Jars.enabled();
            default -> true;
        };
    }

    /**
     * A better version than {@code chosen} (the detectors' answer; {@link LegacyVersion#V1_20_1} when none of them claimed the jar), or null to keep it.
     * {@code mc} is the declared {@code minecraft} range (null: none), {@code forgeMajor} the lower bound of the Forge or loader range (-1: none).
     */
    static Found better(ZipFile zip, Path path, LegacyVersion chosen, String mc, int forgeMajor) throws IOException {
        if (chosen != LegacyVersion.V1_16_5 && !VERSIONS.contains(chosen)) return null;   // 1.15.2 and older jars: func_ ids, their own detectors
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*") || mc.contains("${");
        // a version without brackets is a wish in Maven's syntax: Forge loaded the jar on any version, so the ids answer; it only breaks ties
        boolean wish = !wide && mc.indexOf('[') < 0 && mc.indexOf('(') < 0;
        if (!wide && !wish && chosen != LegacyVersion.V1_16_5 && namesOnly(mc, chosen)) return null;
        Set<String> ids = new TreeSet<>();
        boolean older = ids(zip, ids);
        if (ids.isEmpty()) return null;
        List<LegacyVersion> fit = new ArrayList<>();
        if (!older) for (LegacyVersion v : VERSIONS) if (missing(v, ids, 1).isEmpty()) fit.add(v);
        LegacyVersion name = name(path, false), folder = folder(path);
        if (fit.isEmpty()) {
            if (!wide) return null;
            LegacyVersion v = name != null ? name : folder;
            if (v == null || v == chosen || !enabled(v) || forgeMajor > newestForge(v)) return null;
            int few = ids.size() / 10;
            if (missing(v, ids, few + 1).size() > few) return null;
            return new Found(v, (v == name ? "the file name names it" : "the file is in mods/" + v.id() + "/") + " and it has most of the " + ids.size() + " SRG ids, code for several versions");
        }
        // a Forge bound above every release of the chosen version rules that out as well; not when the range is for another version altogether (1.19.4)
        boolean refused = chosen != LegacyVersion.V1_16_5 && forgeMajor > newestForge(chosen) && (wide || VERSIONS.stream().anyMatch(v -> allows(mc, v)));
        if (!fit.contains(chosen) || refused) {
            List<String> without = chosen == LegacyVersion.V1_16_5 ? List.copyOf(ids) : missing(chosen, ids, 2);
            if (chosen != LegacyVersion.V1_16_5 && !refused && without.size() < 2 && ids.size() < Mc1182Jars.SOLE_ID_CONTEXT) return null;
            // one id may stand in a string: it does not outweigh a file name or a version without brackets that agrees with the detectors
            if (chosen != LegacyVersion.V1_16_5 && !refused && without.size() < 2 && (name == chosen || wish && allows(mc, chosen))) return null;
            // a Forge bound above every release of a version rules it out, whatever the range says and however many ids: that Forge refused the jar
            fit.removeIf(v -> forgeMajor > newestForge(v));
            // a range or a Forge bound for later versions than these (1.19.3, 1.19.4): not one the layer takes, and no older one either
            if (!wide && VERSIONS.stream().noneMatch(v -> allows(mc, v))) fit.removeIf(v -> startsAfter(mc, v));
            else if (!wide && fit.stream().anyMatch(v -> allows(mc, v))) fit.removeIf(v -> !allows(mc, v));
            if (fit.isEmpty()) return null;
            String more = "";
            LegacyVersion v = fit.get(0);
            if (fit.size() > 1) {
                List<LegacyVersion> code = byClasses(zip, fit);
                int pack = packFormat(zip);
                LegacyVersion packed = code.stream().filter(o -> packFormats(o).contains(pack)).findFirst().orElse(null), bare = name(path, true);
                if (code.size() == 1) more = ", its other classes are that version's too";
                else if (code.contains(name)) more = ", the file name names it";
                else if (code.contains(folder)) more = ", the file is in its folder";
                else if (packed != null) more = ", pack.mcmeta pack_format " + pack;
                else if (code.contains(bare)) more = ", the file name names it";
                else more = ", the newest that does";
                v = code.size() == 1 ? code.get(0) : code.contains(name) ? name : code.contains(folder) ? folder : packed != null ? packed : code.contains(bare) ? bare : code.get(0);
            }
            if (!enabled(v)) return null;   // that version is switched off: not hosted as another one
            String lacks = chosen == LegacyVersion.V1_16_5 ? "names of the form " + without.get(0) : without.isEmpty() ? "Forge " + forgeMajor : String.join(", ", without);
            return new Found(v, v.id() + " has all SRG ids of its classes (" + ids.size() + ") and " + chosen.id() + " lacks " + lacks + more);
        }
        for (LegacyVersion v : new LegacyVersion[] {name, folder}) {
            if (v == null) continue;
            if (v == chosen) return null;
            if (!fit.contains(v) || !enabled(v) || forgeMajor > newestForge(v) || !wide && !allows(mc, v) || !byClasses(zip, List.of(chosen, v)).contains(v)) continue;
            return new Found(v, (v == name ? "the file name names it" : "the file is in mods/" + v.id() + "/") + " and its " + ids.size() + " SRG ids fit");
        }
        return null;
    }

    /** Those of {@code fit} the classes allow by the detectors' markers: API a version removed or added. All of them when the markers contradict each other. */
    private static List<LegacyVersion> byClasses(ZipFile zip, List<LegacyVersion> fit) throws IOException {
        int oldest = 0, newest = 4;   // 0: 1.17.1, 1: 1.18.2, 2: 1.19.2, 3: 1.20.1
        if (Mc1171Jars.newerApi(zip) != null) oldest = 1;
        if (Mc1182Jars.newerApi(zip) != null) oldest = 2;
        if (Mc1192Jars.usesLaterApi(zip)) oldest = 3;
        if (Mc1171Jars.classEvidence(zip) != null) newest = 0;
        else if (Mc1182Jars.classEvidence(zip) != null) newest = 1;
        else if (Mc1192Jars.classEvidence(zip) != null) newest = 2;
        List<LegacyVersion> out = new ArrayList<>();
        for (LegacyVersion v : fit) {
            int at = VERSIONS.size() - 1 - VERSIONS.indexOf(v);
            if (at >= oldest && at <= newest) out.add(v);
        }
        return out.isEmpty() ? fit : out;
    }

    /** {@code pack_format} of the jar's {@code pack.mcmeta}, or -1. */
    private static int packFormat(ZipFile zip) throws IOException {
        ZipEntry pack = zip.getEntry("pack.mcmeta");
        if (pack == null) return -1;
        try (InputStream in = zip.getInputStream(pack)) {
            Matcher m = Pattern.compile("\"pack_format\"\\s*:\\s*(\\d{1,4})").matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return m.find() ? Integer.parseInt(m.group(1)) : -1;
        }
    }

    /** The resource and data pack formats of a version. */
    private static Set<Integer> packFormats(LegacyVersion v) {
        return switch (v) {
            case V1_17_1 -> Set.of(7);
            case V1_18_2 -> Set.of(8, 9);
            case V1_19_2 -> Set.of(9, 10);
            default -> Set.of(15);
        };
    }

    /** The first version the range names is a later one than every release of {@code v}. */
    private static boolean startsAfter(String mc, LegacyVersion v) {
        Matcher m = Pattern.compile("1\\.(\\d{1,3})(?:\\.(\\d{1,3}))?").matcher(mc);
        if (!m.find()) return false;
        int minor = Integer.parseInt(m.group(1)), patch = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        int[] last = releases(v)[0];
        return minor > last[1] || minor == last[1] && patch > last[2];
    }

    private static boolean allows(String mc, LegacyVersion v) {
        for (int[] r : releases(v)) if (LegacyJarInspector.rangeContains(mc, r)) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        // a version without brackets ("1.19.2", "1.18,1.18.2") names it, as the detectors read it
        for (String part : mc.split(",")) for (int[] r : releases(v)) if (part.strip().equals("1." + r[1] + "." + r[2]) || r[2] == 0 && part.strip().equals("1." + r[1])) return true;
        return false;
    }

    /** The range allows {@code v} and no other version of the list. */
    private static boolean namesOnly(String mc, LegacyVersion v) {
        for (LegacyVersion o : VERSIONS) if (allows(mc, o) != (o == v)) return false;
        return true;
    }

    /** Up to {@code max} ids of the jar the version's table lacks. A build without that table lacks all of them: it cannot be chosen. */
    private static List<String> missing(LegacyVersion v, Set<String> ids, int max) {
        Set<String> table = SrgMojangTable.ids(v.id());
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            if (table.contains(id)) continue;
            out.add(id);
            if (out.size() == max) break;
        }
        return out;
    }

    private static LegacyVersion folder(Path path) {
        Path parent = path == null ? null : path.toAbsolutePath().getParent();
        if (parent == null || parent.getFileName() == null) return null;
        for (LegacyVersion v : VERSIONS) if (parent.getFileName().toString().equals(v.id())) return v;
        return null;
    }

    /** A full release number ({@code 1.17.1}, {@code 1.19.2}) or one marked as Minecraft's ({@code mc1.17}, {@code 1.17.x}); "1.18" alone may be the mod's own version. */
    private static final Pattern NAMED = Pattern.compile("(?i)(?:(?<=mc)|(?<![0-9.a-z]))1\\.(1[6-9]|2[0-9])(?:\\.([0-9]+|x))?(?![0-9])");

    /** The version of the list the file name names; null when it names none, or several, or another one. {@code bare}: "1.18" alone counts too. */
    static LegacyVersion name(Path path, boolean bare) {
        if (path == null || path.getFileName() == null) return null;
        String file = path.getFileName().toString();
        Set<LegacyVersion> named = new LinkedHashSet<>();
        for (Matcher m = NAMED.matcher(file); m.find(); ) {
            boolean marked = m.start() >= 2 && file.substring(m.start() - 2, m.start()).equalsIgnoreCase("mc");
            if (m.group(2) == null && !marked && !bare) continue;
            int patch = m.group(2) == null || m.group(2).equalsIgnoreCase("x") ? 0 : m.group(2).length() > 3 ? 999 : Integer.parseInt(m.group(2));
            LegacyVersion hit = null;
            for (LegacyVersion v : VERSIONS) for (int[] r : releases(v)) if (r[1] == Integer.parseInt(m.group(1)) && r[2] == patch) hit = v;
            named.add(hit);
        }
        return named.size() == 1 ? named.iterator().next() : null;
    }

    private static final Pattern ID = Pattern.compile("(?<![A-Za-z0-9_$])(?:[mf]_\\d+_|func_\\d+_[A-Za-z]+_?|field_\\d+_[A-Za-z]+_?)(?![A-Za-z0-9_$])");

    /** Adds the distinct {@code m_}/{@code f_} ids in the jar's classes; true when it also carries {@code func_}/{@code field_} ids (code for 1.16.5 and older). */
    private static boolean ids(ZipFile zip, Set<String> out) throws IOException {
        boolean older = false;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
            String bytes;
            try (InputStream in = zip.getInputStream(e)) {
                bytes = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
            }
            for (Matcher m = ID.matcher(bytes); m.find(); ) {
                if (m.group().startsWith("fu") || m.group().startsWith("fi")) older = true;
                else out.add(m.group());
            }
        }
        return older;
    }
}
