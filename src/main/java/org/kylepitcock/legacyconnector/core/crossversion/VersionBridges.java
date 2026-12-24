package org.kylepitcock.legacyconnector.core.crossversion;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.kylepitcock.legacyconnector.core.LegacyLifecycle;
import org.kylepitcock.legacyconnector.core.LegacyModRecord;
import org.kylepitcock.legacyconnector.core.LegacyMods;

/**
 * Declared version bridges: a hosted release of a mod for one legacy version that answers another version's add-ons, which reach that mod by
 * data only ({@code Loader.isModLoaded}, {@code GameRegistry.findItem} with the old release's names and metadata, the ore dictionary, IMC).
 * Such add-ons never link to the mod's classes, so {@code CrossVersionFit} leaves the mod absent for their version; plain presence of the mod
 * in another version flips nothing. A bridge is declared (by a labelled class under {@code compat/}, with the old release's item and block
 * names) and is active while the hosted release runs and the add-ons' own release of the mod is not installed. Then:
 * <ul>
 * <li>the mod counts as loaded for the add-ons' version ({@link #loaded});</li>
 * <li>the old names are items and blocks of that version from its preInit on, bound to the hosted release's items once they exist
 *     ({@link #itemsReady}; the version's side: {@code VersionBridges1710});</li>
 * <li>the ore dictionary answers across versions already ({@link CrossOreDict}); messages whose format changed go through a
 *     {@link CrossImc#registerTranslator translator}.</li>
 * </ul>
 */
public final class VersionBridges {
    /**
     * @param fromFamily the add-ons' version ("1.7.10")
     * @param legacyId   the mod id the add-ons use ("EnderIO")
     * @param toFamily   the hosted release's version ("1.12.2")
     * @param hostId     the hosted release's mod id and default item namespace ("enderio")
     * @param items      old item name to its subtypes' targets by meta: {@code "path:meta"} or {@code "namespace:path:meta"}, alternatives
     *                   split by {@code |} (the first that exists wins)
     * @param blocks     the same for old block names (targets are the hosted blocks' items)
     */
    public record Bridge(String fromFamily, String legacyId, String toFamily, String hostId, Map<String, String[]> items, Map<String, String[]> blocks) {}

    /** A version's items by name: the modern item of {@code namespace:path} at {@code meta}, or null. */
    public interface Items {
        net.minecraft.world.item.Item item(String namespace, String path, int meta);
    }

    private static final List<Bridge> BRIDGES = new CopyOnWriteArrayList<>();
    private static final Map<String, Items> ITEMS = new ConcurrentHashMap<>();
    private static final Map<String, List<Runnable>> READY = new ConcurrentHashMap<>();

    private VersionBridges() {}

    public static void declare(Bridge bridge) {
        BRIDGES.add(bridge);
    }

    public static List<Bridge> bridges() {
        return BRIDGES;
    }

    /** The hosted release runs (or partly does) and the add-ons' own release of the mod is not installed. */
    public static boolean active(Bridge b) {
        LegacyModRecord hosted = null;
        for (LegacyModRecord r : LegacyMods.all()) {
            if (r.legacyId == null) continue;
            String family = LegacyMods.family(r.version);
            if (family.equals(b.fromFamily()) && r.legacyId.equalsIgnoreCase(b.legacyId())) return false;
            if (family.equals(b.toFamily()) && r.legacyId.equalsIgnoreCase(b.hostId())) hosted = r;
        }
        return hosted != null && (!LegacyLifecycle.hasFailed(hosted) || LegacyLifecycle.isPartlyLoaded(hosted));
    }

    /** Whether an active bridge answers {@code id} (any case) for the mods of {@code family}. */
    public static boolean loaded(String family, String id) {
        if (id == null || BRIDGES.isEmpty()) return false;
        for (Bridge b : BRIDGES) {
            if (!b.fromFamily().equals(family) || !b.legacyId().equalsIgnoreCase(id)) continue;
            try {
                if (active(b)) return true;
            } catch (RuntimeException | LinkageError ignored) {
                // a bridge that cannot tell is not there
            }
        }
        return false;
    }

    /** A version's item lookup, used to bind bridged names to that version's items. */
    public static void registerItems(String family, Items items) {
        ITEMS.put(family, items);
    }

    /** One option of a bridge target: the hosted version's {@code namespace:path} at {@code meta}. */
    record Option(String namespace, String path, int meta) {
        @Override
        public String toString() {
            return namespace + ":" + path + ":" + meta;
        }
    }

    /** A bridge target's options in order ({@code "path:meta"} or {@code "namespace:path:meta"}, split by {@code |}); malformed ones left out. */
    static List<Option> options(Bridge b, String target) {
        List<Option> out = new java.util.ArrayList<>();
        for (String option : target.split("\\|")) {
            String[] parts = option.trim().split(":");
            if (parts.length < 2 || parts.length > 3) continue;
            try {
                int meta = Integer.parseInt(parts[parts.length - 1]);
                out.add(new Option((parts.length == 3 ? parts[0] : b.hostId()).toLowerCase(Locale.ROOT), parts[parts.length - 2], meta));
            } catch (NumberFormatException e) {
                // left out
            }
        }
        return out;
    }

    private static net.minecraft.world.item.Item lookup(Items items, Option o) {
        try {
            return items.item(o.namespace(), o.path(), o.meta());
        } catch (RuntimeException | LinkageError e) {
            return null; // a target the version cannot look up is not there
        }
    }

    /** The modern item of the first existing option of a bridge target, or null. */
    public static net.minecraft.world.item.Item item(Bridge b, String target) {
        Items items = ITEMS.get(b.toFamily());
        if (items == null) return null;
        for (Option o : options(b, target)) {
            var item = lookup(items, o);
            if (item != null) return item;
        }
        return null;
    }

    /** The first existing option of a bridge target as {@code namespace:path:meta} in the hosted version's names, or null. */
    public static String targetName(Bridge b, String target) {
        Items items = ITEMS.get(b.toFamily());
        if (items == null) return null;
        for (Option o : options(b, target)) if (lookup(items, o) != null) return o.toString();
        return null;
    }

    /** Runs {@code r} each time {@code family}'s items are ready (after its registry events, and again once its subtypes are complete). */
    public static void onItemsReady(String family, Runnable r) {
        READY.computeIfAbsent(family, f -> new CopyOnWriteArrayList<>()).add(r);
    }

    /** {@code family}'s items exist (its platform calls this). */
    public static void itemsReady(String family) {
        for (Runnable r : READY.getOrDefault(family, List.of())) r.run();
    }
}
