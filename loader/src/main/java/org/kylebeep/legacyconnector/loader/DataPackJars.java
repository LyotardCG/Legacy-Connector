package org.kylebeep.legacyconnector.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Data packs in a mod jar (Modrinth wraps a data pack in a jar with a {@code mods.toml} that names no Minecraft version and one empty class): no code tells
 * the version, but {@code pack.mcmeta} does, and the pack's files are in that version's formats. Asked after the version detectors of the in-place chain
 * found nothing; the jar is then converted from that version's data formats.
 */
final class DataPackJars {
    /** The data pack format of Minecraft 1.21 and 1.21.1. */
    private static final int HOST_FORMAT = 48;
    /** Registry folders under {@code data/<namespace>/} as 1.21 names them; older versions have the plural. */
    private static final Set<String> FOLDERS_1_21 = Set.of("recipe", "loot_table", "advancement", "structure", "function", "predicate", "item_modifier",
            // registries and NeoForge folders 1.20.1 did not have
            "enchantment", "enchantment_provider", "jukebox_song", "painting_variant", "banner_pattern", "wolf_variant", "data_maps", "neoforge");
    private static final Set<String> TAG_FOLDERS_1_21 = Set.of("item", "block", "function", "entity_type", "fluid", "game_event");

    private static final Set<String> OLD_FOLDERS = Set.of("recipes", "loot_tables", "advancements", "structures", "functions", "predicates", "item_modifiers");
    private static final Set<String> OLD_TAG_FOLDERS = Set.of("items", "blocks", "functions", "entity_types", "fluids", "game_events");

    private DataPackJars() {}

    /** The formats a pack.mcmeta declares: its {@code pack_format} and, where it names several, the range of {@code supported_formats}. */
    private record Formats(int format, int min, int max, boolean hostOverlay) {
        boolean hasHost() {
            return hostOverlay || min <= HOST_FORMAT && max >= HOST_FORMAT;
        }
    }

    /**
     * The version the pack's format belongs to ({@code V1_20_1} for the formats of 1.19.3 to 1.20.1), null when the jar has code that uses the game, ships no
     * data, or its files are newer than the format. A pack for several versions is read as the newest hosted one of them.
     */
    static LegacyVersion version(ZipFile zip) throws IOException {
        Formats f = formats(zip);
        if (f == null) return null;
        int format = f.format();
        LegacyVersion v = null;
        for (int n = Math.min(f.max(), 15); n >= f.min() && v == null; n--) {
            v = of(n);
            format = n;
        }
        if (v == null) return null;
        boolean data = false;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            String n = e.getName();
            if (n.startsWith("data/") && !e.isDirectory()) {
                data = true;
                // a mod jar names its resource format as often as its data format: 9 is 1.18.2's data and 1.19.2's resources, and structures are 1.19's
                if (format == 9 && n.contains("/worldgen/structure/") && Mc1192Jars.enabled()) v = LegacyVersion.V1_19_2;
                // a format number left behind: placed features are 1.18's, structures 1.19's
                else if (format < 8 && n.contains("/worldgen/placed_feature/") || format < 9 && n.contains("/worldgen/structure/")) return null;
            }
            String refs = ClassRefs.of(zip, e);
            if (refs != null && (refs.contains("net/minecraft/") || refs.contains("net/minecraftforge/"))) return null;
        }
        return data ? v : null;
    }

    /** Data formats and resource formats of the hosted versions; they differ from 1.18.2 on (8 and 9, 9 and 10, 12 and 13 around 1.19.4). */
    private static LegacyVersion of(int format) {
        return switch (format) {
            case 4 -> Mc1144Jars.enabled() ? LegacyVersion.V1_14_4 : null;
            case 5 -> Mc1152Jars.enabled() ? LegacyVersion.V1_15_2 : null;
            case 6 -> Mc1165Jars.enabled() ? LegacyVersion.V1_16_5 : null;
            case 7 -> Mc1171Jars.enabled() ? LegacyVersion.V1_17_1 : null;
            case 8, 9 -> Mc1182Jars.enabled() ? LegacyVersion.V1_18_2 : null;
            case 10 -> Mc1192Jars.enabled() ? LegacyVersion.V1_19_2 : null;
            // 1.19.3, 1.19.4 (not hosted, nearest to 1.20.1) and 1.20.1
            case 12, 13, 15 -> LegacyVersion.V1_20_1;
            default -> null;
        };
    }

    /**
     * Whether a pack is left to the game: it is made for it ({@link #nativePack}), has code that uses NeoForge, or has no folder that 1.21 stopped reading.
     * Asked for a jar whose {@code neoforge.mods.toml} (which converters add to every data pack) names no Minecraft version. The format number alone
     * proves nothing: native mods often carry an old one.
     */
    static boolean forHost(ZipFile zip) throws IOException {
        Formats f = formats(zip);
        if (f == null || f.hasHost()) return true;
        Contents c = contents(zip);
        return c.newFolders() || c.neoForge() || !c.oldFolders();
    }

    /**
     * Whether a jar is a data pack without code for 1.21.1: it declares that data format (also for an overlay) or has a folder as 1.21 names it. A converter's
     * wrapper class with Forge's entry annotation is no sign of a Forge mod; the game loads such a jar without an entry class.
     */
    static boolean nativePack(ZipFile zip) throws IOException {
        Contents c = contents(zip);
        if (!c.data() || c.code()) return false;
        Formats f = formats(zip);
        return c.newFolders() || f != null && f.hasHost();
    }

    /** What a jar holds: data files, folders under 1.21's names and under the older ones, code that uses the game or Forge, code that uses NeoForge. */
    private record Contents(boolean data, boolean newFolders, boolean oldFolders, boolean code, boolean neoForge) {}

    private static Contents contents(ZipFile zip) throws IOException {
        boolean data = false, now = false, old = false, code = false, neoForge = false;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            String[] p = e.getName().split("/");
            if (p.length > 3 && p[0].equals("data") && !e.isDirectory()) {
                data = true;
                boolean tag = p.length > 4 && p[2].equals("tags");
                now |= FOLDERS_1_21.contains(p[2]) || tag && TAG_FOLDERS_1_21.contains(p[3]);
                old |= OLD_FOLDERS.contains(p[2]) || tag && OLD_TAG_FOLDERS.contains(p[3]);
            }
            if (code && neoForge) continue;
            String refs = ClassRefs.of(zip, e); // annotations do not count
            if (refs == null) continue;
            code |= refs.contains("net/minecraft/") || refs.contains("net/minecraftforge/");
            neoForge |= refs.contains("net/neoforged/");
        }
        return new Contents(data, now, old, code, neoForge);
    }

    private static Formats formats(ZipFile zip) throws IOException {
        ZipEntry meta = zip.getEntry("pack.mcmeta");
        if (meta == null) return null;
        try (InputStream in = zip.getInputStream(meta)) {
            JsonElement root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            if (!(root instanceof JsonObject o) || !(o.get("pack") instanceof JsonObject pack) || !pack.has("pack_format")) return null;
            int format = pack.get("pack_format").getAsInt();
            boolean host = false;
            if (o.get("overlays") instanceof JsonObject overlays && overlays.get("entries") instanceof JsonArray entries) {
                for (JsonElement e : entries) {
                    int[] r = e instanceof JsonObject overlay ? range(overlay.get("formats")) : null;
                    host |= r != null && r[0] <= HOST_FORMAT && r[1] >= HOST_FORMAT;
                }
            }
            int[] r = range(pack.get("supported_formats"));
            return r != null ? new Formats(format, r[0], r[1], host) : new Formats(format, format, format, host);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** A format range as the game reads it: one number, {@code [min, max]} or {@code {min_inclusive, max_inclusive}}; null when there is none. */
    private static int[] range(JsonElement e) {
        if (e instanceof JsonArray a && a.size() == 2) return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()};
        if (e instanceof JsonObject r) return new int[] {r.get("min_inclusive").getAsInt(), r.get("max_inclusive").getAsInt()};
        return e != null && e.isJsonPrimitive() ? new int[] {e.getAsInt(), e.getAsInt()} : null;
    }
}
