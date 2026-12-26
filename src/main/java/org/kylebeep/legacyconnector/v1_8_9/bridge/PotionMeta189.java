package org.kylebeep.legacyconnector.v1_8_9.bridge;

/** 1.8 potion damage values (bits 0-3 the kind, bit 5 tier II, bit 6 extended) as the potion type names 1.9 introduced. */
public final class PotionMeta189 {
    private static final String[] KINDS = {null, "regeneration", "swiftness", "fire_resistance", "poison", "healing", "night_vision", null, "weakness",
            "strength", "slowness", "leaping", "harming", "water_breathing", "invisibility", null};
    private static final java.util.Set<String> STRONG = java.util.Set.of("regeneration", "swiftness", "poison", "healing", "strength", "leaping", "harming");
    private static final java.util.Set<String> INSTANT = java.util.Set.of("healing", "harming");

    private PotionMeta189() {}

    /** The type's path ("long_swiftness"); a value without an effect is a base potion (16 awkward, 32 thick, mundane). A kind without the asked form is the plain one. */
    public static String type(int meta) {
        String kind = KINDS[meta & 15];
        if (kind == null) return (meta & 0x6000) != 0 ? "mundane" : (meta & 16) != 0 ? "awkward" : (meta & 32) != 0 ? "thick" : "mundane";
        if ((meta & 32) != 0 && STRONG.contains(kind)) return "strong_" + kind;
        if ((meta & 64) != 0 && !INSTANT.contains(kind)) return "long_" + kind;
        return kind;
    }
}
