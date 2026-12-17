package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/**
 * Forge 36's {@code Item.Properties.setISTER(Supplier<Callable<ItemStackTileEntityRenderer>>)}: the item renderer of an item, given with its properties.
 * Forge 37 asked the item for it ({@code initializeClient}); NeoForge 1.21.1 takes it in {@code RegisterClientExtensionsEvent}, where {@link Client1165}
 * hands every recorded one over. Common code: the renderer types stay erased here.
 */
public final class Isters1165 {
    private Isters1165() {}

    private static final Map<Item.Properties, Supplier<Callable<?>>> PROPERTIES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Item, Supplier<Callable<?>>> ITEMS = Collections.synchronizedMap(new LinkedHashMap<>());

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Item.Properties setISTER(Item.Properties p, Supplier ister) {
        if (ister != null) PROPERTIES.put(p, (Supplier<Callable<?>>) ister);
        return p;
    }

    /** Called when an item is built ({@code Item} constructor, through {@link Harvest1165#itemMade}). */
    static void itemMade(Item item, Item.Properties p) {
        if (PROPERTIES.isEmpty()) return;
        Supplier<Callable<?>> ister = PROPERTIES.get(p);
        if (ister != null) ITEMS.put(item, ister);
    }

    /** The items built with a renderer, and the renderer's supplier. */
    static Map<Item, Supplier<Callable<?>>> items() {
        synchronized (ITEMS) {
            return Map.copyOf(ITEMS);
        }
    }

    static Supplier<Callable<?>> of(Item item) {
        return ITEMS.get(item);
    }
}
