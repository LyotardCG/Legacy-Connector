package org.kylebeep.legacyconnector.core.crossversion;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * Tool materials, armor materials and item rarities across versions. Each version has its own enum-shaped class for them (1.7.10's
 * {@code Item.ToolMaterial} enum, 1.12.2's class with {@code values()}), and mods add constants with {@code EnumHelper}: a 1.12.2 add-on
 * reading the material a 1.7.10 mod made ({@code BotaniaAPI.manasteelToolMaterial}) gets the same material in its own version's class.
 * The neutral records here are the "modern" form {@link CrossVersion} converts through; a vanilla constant maps to the other version's
 * constant of that name (CLOTH and LEATHER, EMERALD and DIAMOND are the same material), a mod's constant to the other version's constant of
 * its name, else to a new one with the same stats, made once per original (EnumHelper's way), so converting it back gives the original.
 */
public final class CrossMaterials {
    private CrossMaterials() {}

    /**
     * A tool material.
     *
     * @param origin     the object it was first made from (the conversions keep one constant per original and version)
     * @param repairItem the modern item that repairs it, or null
     */
    public record Tool(Object origin, String name, int harvestLevel, int maxUses, float efficiency, float damage, int enchantability, Object repairItem) {}

    /**
     * An armor material.
     *
     * @param durabilityFactor   the factor the per-piece base durability is multiplied by (the same in every version)
     * @param reductionHeadFirst damage reduction of helmet, chestplate, leggings, boots (1.7.10's armor type order)
     */
    public record Armor(Object origin, String name, int durabilityFactor, int[] reductionHeadFirst, int enchantability, float toughness, Object repairItem) {}

    /** An item rarity: {@code formatting} is the colour's formatting name (WHITE, AQUA, ...). */
    public record Rarity(Object origin, String name, String formatting, String displayName) {}

    /** Original to its counterpart per family. */
    private static final Map<Object, Map<String, Object>> MADE = Collections.synchronizedMap(new WeakHashMap<>());
    /** The counterparts made here (not the constants found by name). */
    private static final java.util.Set<Object> CREATED = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    /** Counterpart to the original it was made for. */
    private static final Map<Object, Object> ORIGIN = Collections.synchronizedMap(new WeakHashMap<>());

    /** The original an object stands for (itself when it is one). */
    public static Object origin(Object value) {
        Object o = ORIGIN.get(value);
        return o == null ? value : o;
    }

    /**
     * {@code origin}'s counterpart in {@code family}: the original itself when it is of that family, else the one found or made once by
     * {@code find} (a constant of that name) or {@code make} (a new constant with the same stats).
     */
    public static Object in(String family, Object origin, Supplier<Object> find, Supplier<Object> make) {
        if (origin != null && family.equals(CrossVersion.familyOf(origin.getClass()))) return origin;
        synchronized (MADE) {
            Map<String, Object> per = MADE.computeIfAbsent(origin, k -> new java.util.HashMap<>());
            Object out = per.get(family);
            if (out != null) return out;
            out = find.get();
            if (out != null && standsForAnother(out, origin)) out = null;
            if (out == null) {
                out = make.get();
                if (out != null) CREATED.add(out);
            }
            if (out != null) {
                per.put(family, out);
                ORIGIN.putIfAbsent(out, origin);
            }
            return out;
        }
    }

    /**
     * Whether {@code found} was made here for another constant of {@code origin}'s own version: two constants of one version that share a name (two mods'
     * STEEL) are two materials, so each gets its own counterpart.
     */
    private static boolean standsForAnother(Object found, Object origin) {
        if (origin == null || !CREATED.contains(found)) return false;
        Object first = ORIGIN.get(found);
        return first != null && first != origin && java.util.Objects.equals(CrossVersion.familyOf(first.getClass()), CrossVersion.familyOf(origin.getClass()));
    }

    /**
     * A constant's name as every version knows it: upper case without underscores (1.7.10's waterCreature is 1.12's WATER_CREATURE), with the
     * versions' vanilla renames folded (CLOTH = LEATHER, EMERALD = DIAMOND).
     */
    public static String canonical(String name) {
        String n = name == null ? "" : name.toUpperCase(Locale.ROOT).replace("_", "");
        return switch (n) {
            case "CLOTH" -> "LEATHER";
            case "EMERALD" -> "DIAMOND";
            case "CHAINMAIL" -> "CHAIN";
            default -> n;
        };
    }

    /** The constant among {@code values} whose canonical name is {@code name}'s, or null (also for a blank name, which identifies nothing). */
    public static <T> T byName(T[] values, java.util.function.Function<T, String> nameOf, String name) {
        String want = canonical(name);
        if (want.isBlank()) return null;
        for (T v : values) if (canonical(nameOf.apply(v)).equals(want)) return v;
        return null;
    }
}
