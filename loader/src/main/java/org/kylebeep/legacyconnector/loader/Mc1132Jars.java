package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.13.2 (Forge 25) jars: recognised among the {@code mods.toml} jars the inspector takes for the in-place Forge chain, and marked
 * {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_13_2}. The hosted version stays {@link LegacyVersion#V1_20_1}. The jar's MCP class names and
 * {@code func_}/{@code field_} ids are renamed to Mojang's 1.14.4 names ({@code mapping.SrgJoin1132}: Mojang has none for 1.13.2), then forward stage Y0
 * (1.13.2 to 1.14.4, tables in {@code legacyconnector/forward/1.13.2/}) runs in front of the 1.14.4 stage and the stages after it.
 * See docs/wiki/Legacy-1.13.2.md.
 *
 * <p>The inspector asks this class before {@link Mc1144Jars}. A 1.12.2 jar never gets here: it has {@code mcmod.info}, no {@code mods.toml}. Switching it off
 * ({@code versions.minecraft1132=false}) hands such jars to the later versions' rules again.</p>
 */
public final class Mc1132Jars {
    /** The folder {@code mods/1.13.2/} holds 1.13.2 jars only. */
    public static final String FOLDER = "1.13.2";
    public static final String CONFIG_KEY = "versions.minecraft1132";

    private static volatile boolean configured = true;

    private Mc1132Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.13.2 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1132.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /**
     * Why a {@code mods.toml} jar is a Minecraft 1.13.x jar, or null. {@code mc} is the {@code minecraft} dependency range (null: none declared),
     * {@code forgeMajor} the lower bound of the Forge (or loader) range (-1: none).
     * <ol>
     *   <li>Forge 26 or later, a range that names no 1.13 version, or classes with names only 1.14 and later have: not 1.13;</li>
     *   <li>a {@code minecraft} range that contains a 1.13 version and nothing newer ({@code [1.13.2]});</li>
     *   <li>otherwise: classes that use names 1.14 dropped ({@link #ONLY_113}), or the file sitting in {@code mods/1.13.2/}.</li>
     * </ol>
     * {@code [25,)} alone decides nothing: later builds carry it too.
     */
    static String evidence(ZipFile zip, Path path, String mc, int forgeMajor) throws IOException {
        if (!enabled() || forgeMajor >= 26) return null;
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*") || mc.contains("${");
        if (!wide && !names113(mc)) return null;
        boolean only = !wide && !Mc1144Jars.names114(mc) && !Mc1144Jars.namesNewer(mc);
        String found = null;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            if (Mc1165Jars.mojangIn(refs) != null) return null;
            for (String marker : SINCE_114) if (refs.contains(marker)) return null;
            if (found == null) for (String marker : ONLY_113) if (refs.contains(marker)) { found = marker; break; }
        }
        if (only) return "mods.toml depends on minecraft " + mc.strip();
        if (found != null) return "classes use " + found.replace('/', '.') + " (a name Minecraft 1.14 dropped)";
        return inFolder(path) ? "the file is in mods/" + FOLDER + "/" : null;
    }

    /** True when a Maven range contains a 1.13 version, or a bare version list names one. */
    static boolean names113(String mc) {
        for (int patch = 2; patch >= 0; patch--) if (LegacyJarInspector.rangeContains(mc, new int[] {1, 13, patch})) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        for (String part : mc.split(",")) if (part.strip().matches("1\\.13(\\.[0-2])?")) return true;
        return false;
    }

    /**
     * Names 1.13.2 has and MCPConfig 1.14.4 has not, and the event package Forge 26 moved. The seven game classes cover 98 of the 100 jars of the
     * 1.13.2 corpus that use any such class; no jar of the 1.14.4 and 1.15.2 corpora that has none of {@link #SINCE_114} uses one.
     */
    static final String[] ONLY_113 = {"net/minecraft/entity/player/EntityPlayer", "net/minecraft/client/gui/GuiScreen", "net/minecraft/init/Items",
            "net/minecraft/init/Blocks", "net/minecraft/entity/EntityLivingBase", "net/minecraft/util/text/TextComponentString",
            "net/minecraft/util/text/TextComponentTranslation", "net/minecraft/util/EnumHand", "net/minecraft/item/ItemSword",
            "net/minecraft/nbt/NBTTagCompound", "net/minecraft/block/state/IBlockState", "net/minecraftforge/fml/common/gameevent/"};

    /** Common names 1.14 introduced: a jar with one was not (only) built for 1.13, whatever else it names (jars with code for several versions). */
    static final String[] SINCE_114 = {"net/minecraft/entity/player/PlayerEntity", "net/minecraft/entity/LivingEntity", "net/minecraft/block/BlockState",
            "net/minecraft/item/Items", "net/minecraft/client/gui/screen/Screen", "net/minecraft/nbt/CompoundNBT", "net/minecraft/entity/player/ServerPlayerEntity"};

    private static boolean inFolder(Path path) {
        return path != null && path.getParent() != null && path.getParent().getFileName() != null && path.getParent().getFileName().toString().equals(FOLDER);
    }
}
