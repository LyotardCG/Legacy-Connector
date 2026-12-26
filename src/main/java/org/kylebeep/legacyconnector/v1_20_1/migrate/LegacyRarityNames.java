package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Rarity;

/** The 1.14.4 to 1.20.1 names of the rarities declared to NeoForge's enum extender (their constant names there are {@code <MODID>_<NAME>}). */
public final class LegacyRarityNames {
    private LegacyRarityNames() {}

    private static final Map<Rarity, String> NAMES = new ConcurrentHashMap<>();

    static void put(Rarity rarity, String name) {
        NAMES.put(rarity, name);
    }

    /** The name the mod passed to {@code Rarity.create}, or null for a rarity no legacy mod created. */
    public static String get(Rarity rarity) {
        return NAMES.get(rarity);
    }
}
