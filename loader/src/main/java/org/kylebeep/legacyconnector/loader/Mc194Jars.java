package org.kylebeep.legacyconnector.loader;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.9.4 (Forge 12.17.x; 1.9 and 1.9.2 jars too) jars: recognised among the jars the inspector files under 1.12.2 and marked
 * {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_9_4}. The jar's hosted version stays 1.12.2 (same shim, same platform); the marker makes the transformer
 * read the tables of {@code legacyconnector/forward/1.9.4/} (the 1.9.4 to 1.10.2 stage, then the stages of 1.10.2 and 1.11.2) and the 1.9.4 MCP names.
 * See docs/wiki/Legacy-1.9.4.md.
 *
 * <p>A jar that says something is only taken for 1.9.x when it says so (declared version, or the folder {@code mods/1.9.4/}): the 1.9 to 1.12 jars share almost
 * all of their code shape, so a class heuristic would claim 1.10 and 1.11 jars as well. One that declares nothing is told by the SRG ids it uses
 * ({@link SrgIdVersion1122}). A jar that also names 1.10 or a later version is left to the later version's recogniser
 * (the newest declared version wins: fewer stages to run).</p>
 *
 * <p>Switching it off ({@code versions.minecraft194=false}) keeps the old behaviour: such jars are translated as plain 1.12.2 jars.</p>
 */
public final class Mc194Jars {
    /** The folder {@code mods/1.9.4/} holds 1.9.x jars only. */
    public static final String FOLDER = "1.9.4";
    public static final String CONFIG_KEY = "versions.minecraft194";
    public static final String PROPERTY = LoaderFlags.MC194.property();

    private static final Pattern NINE = Pattern.compile("(?<![\\d.])1\\.9(\\.\\d+)?(?![\\d])");
    private static final Pattern NEWER = Pattern.compile("(?<![\\d.])1\\.(1[0-9]|2[0-9])(\\.\\d+)?(?![\\d])");

    private static volatile boolean configured = true;

    private Mc194Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.9.4 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC194.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /** Evidence text when the jar (already judged a 1.12.2-family jar that is not 1.11.2) is a 1.9.x jar, else null. */
    static String evidence(ZipFile zip, LegacyJar jar, Map<String, JsonObject> infos) {
        if (!enabled()) return null;
        // the folder is the user's own statement: a jar in mods/1.9.4/ is a 1.9.4 jar whatever else it declares (many 1.9.4 builds also list 1.10.2)
        Path path = jar.path;
        if (path != null && path.getParent() != null && path.getParent().getFileName() != null && path.getParent().getFileName().toString().equals(FOLDER)) {
            return "the file is in mods/" + FOLDER + "/";
        }
        String declared9 = null;
        for (LegacyModDecl decl : jar.mods) {
            Boolean r = declares19(decl.acceptedMinecraftVersions);
            if (r == null) continue;
            if (r) declared9 = "@Mod(acceptedMinecraftVersions=" + decl.acceptedMinecraftVersions + ")";
            else return null;
        }
        for (JsonObject info : infos.values()) {
            if (!info.has("mcversion")) continue;
            String mc = info.get("mcversion").getAsString().strip();
            Boolean r = declares19(mc);
            if (r == null) continue;
            if (r) {
                if (declared9 == null) declared9 = "mcmod.info mcversion=" + mc;
            } else {
                return null;
            }
        }
        return declared9;
    }

    /**
     * True when a version spec names 1.9 (1.9, 1.9.2, 1.9.4) and nothing newer, false when it names 1.10 or newer (the newer version's recogniser takes the
     * jar), null when it names neither (or is absent). Ranges follow Maven's syntax ({@code [1.9,1.10)} stops before 1.10); a plain string is read by its text.
     */
    static Boolean declares19(String spec) {
        if (spec == null || spec.isBlank()) return null;
        boolean ranged = spec.indexOf('[') >= 0 || spec.indexOf('(') >= 0;
        if (ranged) {
            for (int[] newer : new int[][] {{1, 12, 2}, {1, 11, 2}, {1, 11, 0}, {1, 10, 2}, {1, 10, 0}}) {
                if (LegacyJarInspector.rangeContains(spec, newer)) return false;
            }
            boolean has9 = LegacyJarInspector.rangeContains(spec, new int[] {1, 9, 4}) || LegacyJarInspector.rangeContains(spec, new int[] {1, 9, 0})
                    || LegacyJarInspector.rangeContains(spec, new int[] {1, 9, 2});
            return has9 ? Boolean.TRUE : null;
        }
        if (NEWER.matcher(spec).find()) return false;
        return NINE.matcher(spec).find() ? Boolean.TRUE : null;
    }
}
