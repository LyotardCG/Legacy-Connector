package org.kylepitcock.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.17.1 (Forge 37) jars: recognised among the {@code mods.toml} jars the inspector takes for the in-place Forge chain, and marked
 * {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_17_1}. The hosted version stays {@link LegacyVersion#V1_20_1}; the marker makes the transformer
 * run forward stage A2 (1.17.1 to 1.18.2, tables in {@code legacyconnector/forward/1.17.1/}) in front of stages B, C and D, with the 1.17.1 SRG names
 * under the newer ones. 1.17 jars are taken too. See docs/wiki/Legacy-1.17.1.md.
 *
 * <p>The inspector asks this class before {@link Mc1182Jars}: a 1.17.1 jar also carries the 1.18.2 markers of API that 1.19 removed.</p>
 *
 * <p>Switching it off ({@code versions.minecraft1171=false}) keeps the old behaviour: such jars are translated as if they were 1.18.2 jars.</p>
 */
public final class Mc1171Jars {
    /** The folder {@code mods/1.17.1/} holds 1.17.1 jars only. */
    public static final String FOLDER = "1.17.1";
    public static final String CONFIG_KEY = "versions.minecraft1171";

    private static volatile boolean configured = true;

    private Mc1171Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.17.1 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1171.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /**
     * Why a {@code mods.toml} jar is a Minecraft 1.17.x jar, or null. {@code mc} is the {@code minecraft} dependency range (null: none declared),
     * {@code forgeMajor} the lower bound of the Forge (or loader) range (-1: none).
     * <ol>
     *   <li>a {@code minecraft} range that contains a 1.17 version and no 1.18 or later one ({@code [1.17.1,1.18)}, {@code 1.17.1});</li>
     *   <li>Forge 38 or later, or a range that only names 1.18 or later: not 1.17;</li>
     *   <li>Forge 37 (the Forge of 1.17.1) with no range or a wide one, unless the classes use API added in 1.18 or later;</li>
     *   <li>otherwise: classes that use API 1.18 removed ({@link #classEvidence}) or SRG ids only 1.17.1 has, or the file sitting in {@code mods/1.17.1/}.</li>
     * </ol>
     * Forge 36 and older is 1.16.5 (MCP names); the class evidence needs Mojang-named packages, so a 1.16.5 jar never matches it.
     */
    static String evidence(ZipFile zip, Path path, String mc, int forgeMajor) throws IOException {
        if (!enabled()) return null;
        if (mc != null && mc.contains("${")) mc = null;
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*");
        boolean has117 = !wide && names117(mc);
        boolean newer = !wide && namesNewer(mc);
        if (has117 && !newer) return "mods.toml depends on minecraft " + mc.strip();
        if (forgeMajor >= 38) return null;
        if (newer && !has117) return null;
        if (forgeMajor == 37) {
            if (newerApi(zip) != null) return null;
            return (wide ? "" : "mods.toml depends on minecraft " + mc.strip() + " and ") + "needs Forge 37 (Minecraft 1.17 to 1.17.1)";
        }
        if (wide && forgeMajor < 0 && inFolder(path)) return "the file is in mods/" + FOLDER + "/";
        String classes = classEvidence(zip);
        if (classes == null) classes = Mc1182Jars.srgIds(zip, FOLDER, Mc1182Jars.FOLDER);
        return classes;
    }

    /** True when a Maven range contains 1.17 or 1.17.1, or a bare version list names one of them. */
    static boolean names117(String mc) {
        for (int[] v : new int[][] {{1, 17, 1}, {1, 17, 0}}) if (LegacyJarInspector.rangeContains(mc, v)) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        for (String part : mc.split(",")) if (part.strip().matches("1\\.17(\\.[01])?")) return true;
        return false;
    }

    /** True when a range contains 1.18 or later. */
    static boolean namesNewer(String mc) {
        for (int[] v : new int[][] {{1, 18, 0}, {1, 18, 2}, {1, 19, 2}, {1, 20, 1}}) if (LegacyJarInspector.rangeContains(mc, v)) return true;
        return false;
    }

    /** Mojang-named packages (1.17 and later): class evidence counts only in a jar that references one (a 1.16.5 jar has MCP names). */
    private static final String[] MOJANG_PACKAGES = {
            "net/minecraft/world/level/", "net/minecraft/world/entity/", "net/minecraft/world/item/", "net/minecraft/network/chat/",
            "net/minecraft/client/gui/screens/"};

    /**
     * Constant pool markers of 1.17-only API: classes 1.18 removed. Forge 37's {@code fmllegacy}, {@code fmlclient} and {@code fmlserverevents} packages
     * (Forge 38 moved their classes), the feature decorators, the old tick lists, tags before {@code TagKey} ({@code Tag$Named}, {@code SetTag}), block placers
     * and surface builders.
     */
    static final String[] REMOVED_IN_118 = {
            "net/minecraftforge/fmllegacy/", "net/minecraftforge/fmlclient/", "net/minecraftforge/fmlserverevents/",
            "net/minecraft/world/level/levelgen/placement/FeatureDecorator", "net/minecraft/world/level/levelgen/placement/ConfiguredDecorator",
            "net/minecraft/world/level/levelgen/feature/configurations/RangeDecoratorConfiguration", "net/minecraft/world/level/levelgen/Decoratable",
            "net/minecraft/world/level/TickList", "net/minecraft/world/level/ServerTickList", "net/minecraft/tags/Tag$Named", "net/minecraft/tags/SetTag",
            "net/minecraft/world/level/levelgen/feature/blockplacers/", "net/minecraft/world/level/levelgen/surfacebuilders/"};

    /** Classes added in 1.18 or later: a jar that references one is not a 1.17 jar, whatever its metadata says. */
    static final String[] ADDED_IN_118_OR_LATER = {
            "net/minecraft/tags/TagKey", "net/minecraft/world/level/levelgen/placement/PlacedFeature", "net/minecraft/world/level/levelgen/placement/PlacementModifier",
            "net/minecraft/world/ticks/", "net/minecraftforge/network/NetworkRegistry", "net/minecraftforge/registries/RegistryObject",
            "net/minecraftforge/client/ConfigGuiHandler", "net/minecraftforge/event/server/ServerStartingEvent", "net/minecraft/util/RandomSource",
            "net/minecraft/core/registries/BuiltInRegistries"};

    /** The first 1.18+ marker the jar's classes reference ({@link ClassRefs}: not in strings, where mixins name targets), or null. */
    static String newerApi(ZipFile zip) throws IOException {
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            for (String marker : ADDED_IN_118_OR_LATER) if (refs.contains(marker)) return marker;
        }
        return null;
    }

    /** Report text naming the first 1.17-only class the jar's classes use, or null (also when the jar uses API added in 1.18 or is not Mojang-named). */
    static String classEvidence(ZipFile zip) throws IOException {
        String found = null;
        boolean mojang = false;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            for (String marker : ADDED_IN_118_OR_LATER) if (refs.contains(marker)) return null;
            if (!mojang) for (String p : MOJANG_PACKAGES) if (refs.contains(p)) mojang = true;
            if (found == null) {
                for (String marker : REMOVED_IN_118) {
                    if (refs.contains(marker)) {
                        found = marker;
                        break;
                    }
                }
            }
        }
        return found != null && mojang ? "classes use " + found.replace('/', '.') + " (removed in 1.18)" : null;
    }

    private static boolean inFolder(Path path) {
        return path != null && path.getParent() != null && path.getParent().getFileName() != null && path.getParent().getFileName().toString().equals(FOLDER);
    }
}
