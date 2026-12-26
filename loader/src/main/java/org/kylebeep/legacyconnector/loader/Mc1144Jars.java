package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.14.4 (Forge 28; 1.14.2 and 1.14.3 jars, Forge 26 and 27, are taken too) jars: recognised among the {@code mods.toml} jars the inspector takes
 * for the in-place Forge chain, and marked {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_14_4}. The hosted version stays
 * {@link LegacyVersion#V1_20_1}. The jar's MCP class names and {@code func_}/{@code field_} ids are renamed to Mojang's 1.14.4 names, then forward stage
 * Z0 (1.14.4 to 1.15.2, tables in {@code legacyconnector/forward/1.14.4/}) runs in front of the 1.15.2 stage and the stages after it.
 * See docs/wiki/Legacy-1.14.4-Estimate.md.
 *
 * <p>The inspector asks this class before {@link Mc1165Jars} (which otherwise takes every MCP-named jar that declares Forge 28 to 31 or an open range as
 * a 1.16.5 jar). Switching it off ({@code versions.minecraft1144=false}) restores that behaviour.</p>
 */
public final class Mc1144Jars {
    /** The folder {@code mods/1.14.4/} holds 1.14.4 jars only. */
    public static final String FOLDER = "1.14.4";
    public static final String CONFIG_KEY = "versions.minecraft1144";

    private static volatile boolean configured = true;

    private Mc1144Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.14.4 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1144.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /**
     * Why a {@code mods.toml} jar is a Minecraft 1.14.x jar, or null. {@code mc} is the {@code minecraft} dependency range (null: none declared),
     * {@code forgeMajor} the lower bound of the Forge (or loader) range (-1: none).
     * <ol>
     *   <li>a {@code minecraft} range that contains a 1.14 version and nothing newer ({@code [1.14.4]}, {@code [1.14,1.15)}), unless the classes name
     *       methods 1.15 added ({@link #idSince115});</li>
     *   <li>Forge 29 or later, or a range that names no 1.14 version: not 1.14;</li>
     *   <li>otherwise: classes that use MCP class names only 1.14 has ({@link #classEvidence}) or call SRG methods only 1.14 has ({@link #SRG_ONLY_114}) or
     *       a Forge event method only Forge 28 has ({@link #FORGE_ONLY_114}), or the
     *       file sitting in {@code mods/1.14.4/}.</li>
     * </ol>
     * Ranges that name 1.14 and also newer versions ({@code [1.14.4,)}) fall through to the class evidence. The Forge range alone decides nothing: {@code [28,)}
     * is a lower bound that 1.15 and 1.16 builds carry too ({@code Mc1165JarsTest.mcpNamesWithLaxMetadataAre1165}).
     */
    static String evidence(ZipFile zip, Path path, String mc, int forgeMajor) throws IOException {
        if (!enabled()) return null;
        if (mc != null && mc.contains("${")) mc = null;
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*");
        boolean has114 = !wide && names114(mc);
        boolean newer = !wide && namesNewer(mc);
        // a range left over from the 1.14 build of a mod ported to 1.15 ([1.14.4], [1.14]): methods 1.15 added decide against it
        if (has114 && !newer) return idSince115(zip) != null ? null : "mods.toml depends on minecraft " + mc.strip();
        if (forgeMajor >= 29) return null;
        if (!wide && !has114) return null;
        if (Mc1165Jars.mojangApi(zip) != null) return null;
        String classes = classEvidence(zip);
        if (classes != null && idSince115(zip) == null) return classes;   // a class name kept as text by a 1.15 build is no evidence
        String id = Mc1152Jars.srgMember(zip, SRG_ONLY_114);
        if (id != null) return "classes use " + id + " (a Minecraft 1.14 SRG method 1.15 does not have)";
        String forge = idSince115(zip) == null ? Mc1152Jars.srgMember(zip, FORGE_ONLY_114) : null;
        if (forge != null) return "classes call " + forge.replace('/', '.') + " (Forge for Minecraft 1.14 only)";
        // the folder is the user's word: it decides when nothing above ruled 1.14 out (no 1.15+ Forge, no range without 1.14, no Mojang names)
        if (inFolder(path)) return "the file is in mods/" + FOLDER + "/";
        return null;
    }

    /** True when a Maven range contains a 1.14 version, or a bare version list names one. */
    static boolean names114(String mc) {
        for (int patch = 4; patch >= 0; patch--) if (LegacyJarInspector.rangeContains(mc, new int[] {1, 14, patch})) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        for (String part : mc.split(",")) if (part.strip().matches("1\\.14(\\.[0-4])?")) return true;
        return false;
    }

    /** True when a range contains a version after 1.14: 1.15.2 and later. */
    static boolean namesNewer(String mc) {
        for (int[] v : new int[][] {{1, 15, 2}, {1, 16, 5}, {1, 17, 1}, {1, 18, 2}, {1, 19, 2}, {1, 20, 1}}) if (LegacyJarInspector.rangeContains(mc, v)) return true;
        return false;
    }

    /**
     * MCP class names (the names Forge 1.14 mods run with) that 1.14 has and 1.15 and later do not: the 1.14 block render layer, the environment block
     * reader, the model part class of the 1.14 era, the texture object and sprite interfaces, the lazy loader, the culling camera, the old
     * mutable position classes (measured on MCPConfig 1.14.4 against 1.15.2: tools/compat/delta_1144.py; 133 of 417 corpus jars carry one).
     */
    static final String[] MCP_114 = {
            "net/minecraft/util/BlockRenderLayer", "net/minecraft/world/IEnviromentBlockReader",
            "net/minecraft/client/renderer/entity/model/RendererModel", "net/minecraft/client/renderer/texture/ITextureObject",
            "net/minecraft/client/renderer/texture/ISprite", "net/minecraft/client/renderer/model/ModelBox", "net/minecraft/util/LazyLoadBase",
            "net/minecraft/client/renderer/culling/ICamera", "net/minecraft/util/math/BlockPos$PooledMutableBlockPos",
            "net/minecraft/world/storage/loot/ValidationResults", "net/minecraft/client/renderer/culling/ClippingHelper",
            "net/minecraft/util/text/translation/LanguageMap",
            // Forge 28's own config event of the client (Forge 31 posts the mod config events only)
            "net/minecraftforge/fml/client/event/ConfigChangedEvent",
            // Forge 28 names Forge 31 gave up: the in-game overlay before it moved to client/gui, the reload event before it became ModConfig$Reloading
            "net/minecraftforge/client/ForgeIngameGui", "net/minecraftforge/fml/config/ModConfig$ConfigReloading"};

    /**
     * SRG method ids of 1.14.4 that MCPConfig 1.15.2 and 1.16.5 do not have, the commonest ones of the 417-jar corpus: {@code isSneaking}, {@code Block.use},
     * {@code BufferBuilder}'s old chain, {@code render} with a position... 14 corpus jars without a {@code minecraft} range carry one and no class of
     * {@link #MCP_114}; {@link Mc1152Jars} would take them by the classes 1.14 and 1.15 share.
     */
    static final java.util.Set<String> SRG_ONLY_114 = java.util.Set.of("func_70093_af", "func_220051_a", "func_180664_k", "func_181662_b", "func_187315_a",
            "func_222280_a", "func_78088_a", "func_199341_a", "func_78785_a", "func_76986_a", "func_196267_b", "func_74520_c", "func_180494_b", "func_181666_a",
            "func_147117_R", "func_181669_b", "func_178969_c", "func_180434_a", "func_187462_a", "func_70830_n");

    /**
     * {@code getEntityPlayer()} of Forge's player events, with its owner (a mod may have a method of that name itself): Forge 28 kept it beside
     * {@code getPlayer()}, Forge 31 does not have it. A jar hosted as 1.15.2 would keep the call and fail when the event fires.
     */
    static final java.util.Set<String> FORGE_ONLY_114 = java.util.stream.Stream.of("PlayerEvent", "PlayerEvent$BreakSpeed", "PlayerEvent$Clone",
            "PlayerEvent$HarvestCheck", "PlayerEvent$LoadFromFile", "PlayerEvent$NameFormat", "PlayerEvent$SaveToFile", "PlayerEvent$StartTracking",
            "PlayerEvent$StopTracking", "PlayerInteractEvent", "PlayerInteractEvent$EntityInteract", "PlayerInteractEvent$EntityInteractSpecific",
            "PlayerInteractEvent$LeftClickBlock", "PlayerInteractEvent$LeftClickEmpty", "PlayerInteractEvent$RightClickBlock",
            "PlayerInteractEvent$RightClickEmpty", "PlayerInteractEvent$RightClickItem", "AdvancementEvent", "AnvilRepairEvent", "ArrowLooseEvent",
            "ArrowNockEvent", "AttackEntityEvent", "BonemealEvent", "CriticalHitEvent", "EntityItemPickupEvent", "FillBucketEvent", "ItemFishedEvent",
            "ItemTooltipEvent", "PlayerContainerEvent", "PlayerContainerEvent$Open", "PlayerContainerEvent$Close", "PlayerDestroyItemEvent",
            "PlayerFlyableFallEvent", "PlayerSetSpawnEvent", "PlayerSleepInBedEvent", "PlayerWakeUpEvent", "PlayerXpEvent", "PlayerXpEvent$PickupXp",
            "PlayerXpEvent$LevelChange", "PlayerXpEvent$XpChange", "SleepingTimeCheckEvent", "UseHoeEvent")
            .map(e -> "net/minecraftforge/event/entity/player/" + e + ".getEntityPlayer()Lnet/minecraft/entity/player/PlayerEntity;")
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** The highest number of an SRG method id in MCPConfig 1.14.4 (ids are given out in order; 1.15 went on from here). */
    static final int LAST_ID_114 = 225499;

    /**
     * An SRG method id the jar's classes name that was given out after 1.14.4, or null; also null when they call a method only 1.14 has (a jar
     * that picks its calls by version). None of the 420 jars built for 1.14.4 names one without being a 1.15 build, 5 of 406 for 1.15 say [1.14.4] or [1.14].
     */
    static String idSince115(ZipFile zip) throws IOException {
        String found = null;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); found == null && en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
            try (java.io.InputStream in = zip.getInputStream(e)) {
                java.util.regex.Matcher m = SRG_METHOD.matcher(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1));
                while (found == null && m.find()) if (Integer.parseInt(m.group(1)) > LAST_ID_114) found = m.group();
            }
        }
        return found == null || Mc1152Jars.srgMember(zip, SRG_ONLY_114) != null ? null : found;
    }

    private static final java.util.regex.Pattern SRG_METHOD = java.util.regex.Pattern.compile("func_(\\d{6})_[A-Za-z0-9]{1,3}_");

    /** Report text naming the first 1.14-only MCP class the jar's classes use, or null (also when a class references a Mojang-named package). */
    static String classEvidence(ZipFile zip) throws IOException {
        String found = null;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            if (Mc1165Jars.mojangIn(refs) != null) return null;
            if (found == null) for (String marker : MCP_114) if (refs.contains(marker)) { found = marker; break; }
        }
        return found != null ? "classes use " + found.replace('/', '.') + " (Minecraft 1.14 MCP names)" : null;
    }

    private static boolean inFolder(Path path) {
        return path != null && path.getParent() != null && path.getParent().getFileName() != null && path.getParent().getFileName().toString().equals(FOLDER);
    }
}
