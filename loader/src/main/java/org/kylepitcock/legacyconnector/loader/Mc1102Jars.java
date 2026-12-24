package org.kylepitcock.legacyconnector.loader;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Map;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.10.2 (Forge 12.18.x) jars: recognised among the jars the inspector files under 1.12.2 and marked {@link LegacyJar#sourceVersion} =
 * {@link LegacyVersion#V1_10_2}. The jar's hosted version stays 1.12.2 (same shim, same platform); the marker makes the transformer read the tables of
 * {@code legacyconnector/forward/1.11.2/} and then {@code legacyconnector/forward/1.10.2/}, the 1.10.2 MCP names under the 1.11.2 ones, and run the
 * null-as-empty ItemStack pass ({@code transform.Forward1102}). See docs/wiki/Legacy-1.10.2.md.
 *
 * <p>The inspector asks this class BEFORE {@link Mc1112Jars}: the class evidence of 1.11.2 (the old registry/render names) holds for 1.10.2 jars as well.
 * Switching it off ({@code versions.minecraft1102=false}) leaves such jars to {@link Mc1112Jars} (the 1.11.2 tables without the 1.10.2 ones).</p>
 */
public final class Mc1102Jars {
    /** The folder {@code mods/1.10.2/} holds 1.10.2 jars only. */
    public static final String FOLDER = "1.10.2";
    public static final String CONFIG_KEY = "versions.minecraft1102";
    public static final String PROPERTY = LoaderFlags.MC1102.property();

    private static volatile boolean configured = true;

    private Mc1102Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.10.2 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1102.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /** Evidence text when the jar (already judged a 1.12.2-family jar) is a 1.10.2 jar, else null. */
    static String evidence(ZipFile zip, LegacyJar jar, Map<String, JsonObject> infos) {
        if (!enabled()) return null;
        boolean declaredNewer = false;
        String declared110 = null;
        for (LegacyModDecl decl : jar.mods) {
            Boolean r = declares110(decl.acceptedMinecraftVersions);
            if (r == null) continue;
            if (r) declared110 = "@Mod(acceptedMinecraftVersions=" + decl.acceptedMinecraftVersions + ")";
            else declaredNewer = true;
        }
        for (JsonObject info : infos.values()) {
            if (!info.has("mcversion")) continue;
            String mc = info.get("mcversion").getAsString().strip();
            if (mc.startsWith("1.12") || mc.startsWith("1.11")) declaredNewer = true;
            else if (mc.startsWith("1.10") && declared110 == null) declared110 = "mcmod.info mcversion=" + mc;
        }
        if (declaredNewer) return null;
        if (declared110 != null) return declared110;
        Path path = jar.path;
        if (path != null && path.getParent() != null && path.getParent().getFileName() != null && path.getParent().getFileName().toString().equals(FOLDER)) {
            return "the file is in mods/" + FOLDER + "/";
        }
        return classEvidence(zip);
    }

    /**
     * True when a version spec names 1.10 and neither 1.11 nor 1.12, false when it names one of those, null when it names none of them (or is absent). Ranges
     * follow Maven's syntax ({@code [1.10,1.11)} stops before 1.11); a plain string is read by its text.
     */
    static Boolean declares110(String spec) {
        if (spec == null || spec.isBlank()) return null;
        boolean ranged = spec.indexOf('[') >= 0 || spec.indexOf('(') >= 0;
        boolean newer = ranged
                ? LegacyJarInspector.rangeContains(spec, new int[] {1, 12, 2}) || LegacyJarInspector.rangeContains(spec, new int[] {1, 11, 2})
                        || LegacyJarInspector.rangeContains(spec, new int[] {1, 11, 0})
                : spec.contains("1.12") || spec.contains("1.11");
        if (newer) return false;
        boolean has110 = ranged
                ? LegacyJarInspector.rangeContains(spec, new int[] {1, 10, 2}) || LegacyJarInspector.rangeContains(spec, new int[] {1, 10, 0})
                : spec.contains("1.10");
        return has110 ? Boolean.TRUE : null;
    }

    private static final String ITEM_STACK = "Lnet/minecraft/item/ItemStack;";

    /**
     * A jar that declares no version: the 1.10 shape of the item and block hooks gives it away. 1.10's {@code Item.onItemUse} and {@code onItemRightClick}
     * take the stack as their first parameter, and {@code Block.onBlockActivated} takes the held stack ({@code func_180614_a}, {@code func_77659_a},
     * {@code func_180639_a}); 1.11 dropped it. Any use of a 1.12-only name means 1.12.
     */
    private static String classEvidence(ZipFile zip) {
        byte[][] ten = {
                ("(" + ITEM_STACK + "Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;"
                        + "Lnet/minecraft/util/EnumHand;Lnet/minecraft/util/EnumFacing;FFF)Lnet/minecraft/util/EnumActionResult;").getBytes(StandardCharsets.ISO_8859_1),
                ("(" + ITEM_STACK + "Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/EnumHand;)"
                        + "Lnet/minecraft/util/ActionResult;").getBytes(StandardCharsets.ISO_8859_1),
                ("(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/entity/player/EntityPlayer;"
                        + "Lnet/minecraft/util/EnumHand;" + ITEM_STACK + "Lnet/minecraft/util/EnumFacing;FFF)Z").getBytes(StandardCharsets.ISO_8859_1)};
        byte[][] twelve = {
                "RegistryEvent$Register".getBytes(StandardCharsets.ISO_8859_1),
                "net/minecraft/client/util/ITooltipFlag".getBytes(StandardCharsets.ISO_8859_1),
                "net/minecraft/client/renderer/BufferBuilder".getBytes(StandardCharsets.ISO_8859_1),
                "net/minecraft/util/NonNullList".getBytes(StandardCharsets.ISO_8859_1)};
        boolean hit = false;
        try {
            Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory() || !e.getName().endsWith(".class")) continue;
                byte[] b;
                try (var in = zip.getInputStream(e)) {
                    b = in.readAllBytes();
                }
                for (byte[] t : twelve) if (indexOf(b, t)) return null;
                if (!hit) for (byte[] t : ten) if (indexOf(b, t)) { hit = true; break; }
            }
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
        return hit ? "overrides the 1.10 item/block hooks (the held ItemStack parameter of onItemUse, onItemRightClick or onBlockActivated) and uses no 1.11 or 1.12 names" : null;
    }

    private static boolean indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            if (haystack[i] != needle[0]) continue;
            for (int j = 1; j < needle.length; j++) if (haystack[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }
}
