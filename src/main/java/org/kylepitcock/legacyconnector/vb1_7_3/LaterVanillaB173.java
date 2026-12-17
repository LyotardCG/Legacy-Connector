package org.kylepitcock.legacyconnector.vb1_7_3;

import java.util.Set;
import legacyconnector.vb1_7_3.net.minecraft.item.Item;
import org.kylepitcock.legacyconnector.core.LaterVanillaItems;

/**
 * Beta mods' own plain items of later vanilla (mutton, rabbit, prismarine shards, ...): such an item is the vanilla item in the modern game,
 * and the vanilla item reads back to legacy code as the mod's own id ({@link LaterVanillaItems}; {@link StacksB173} converts). Beta food is
 * eaten in {@code use}, the layer's own food class: a mod class overriding {@code use} has behaviour of its own and stays the mod's.
 */
public final class LaterVanillaB173 {
    private LaterVanillaB173() {}

    private static final Set<String> COSMETIC = Set.of("getTextureId", "getTranslatedName", "getTranslationKey", "getColorMultiplier",
            "isHandheld", "isHandheldRod", "toString");

    public static final LaterVanillaItems<Item> ITEMS = new LaterVanillaItems<>(StacksB173::hadVanilla, COSMETIC);

    /** Called for every mod item registered (not block items). */
    static void consider(Item item) {
        if (item == null || item instanceof legacyconnector.vb1_7_3.net.minecraft.item.BlockItem || item.hasSubtypes() || item.isDamageable()) return;
        String name = item.getTranslationKey();
        if (name == null) return;
        try {
            if (ITEMS.consider(item, name) != null) StacksB173.invalidateReverse();
        } catch (RuntimeException | LinkageError e) {
            // stays the mod's item
        }
    }
}
