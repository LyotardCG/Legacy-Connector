package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent;

/**
 * Burn times that 1.20.1 items carried in their own {@code getBurnTime} override, where the 1.21.1 build of their library class dropped the field (the
 * furnace fuel is a data map there): the loader hands the value over when the item is constructed ({@code lib-calls.tsv}), and a HIGHEST listener of
 * {@link FurnaceFuelBurnTimeEvent} answers it as the item's own value, before other mods' listeners, as the item override came first in 1.20.1.
 */
public final class LegacyFuel1201 {
    private static final Map<Item, Integer> BURN_TIMES = new ConcurrentHashMap<>();

    private LegacyFuel1201() {}

    /** The burn time of an item, in ticks; 0 or less leaves the item to the data map. */
    public static void set(Item item, int ticks) {
        if (ticks > 0) BURN_TIMES.put(item, ticks);
        else BURN_TIMES.remove(item);
    }

    public static int get(Item item) {
        return BURN_TIMES.getOrDefault(item, 0);
    }

    public static void onBurnTime(FurnaceFuelBurnTimeEvent event) {
        if (BURN_TIMES.isEmpty() || event.getItemStack().isEmpty()) return;
        Integer ticks = BURN_TIMES.get(event.getItemStack().getItem());
        if (ticks != null) event.setBurnTime(ticks);
    }
}
