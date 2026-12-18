package org.kylepitcock.legacyconnector.compat;

import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Forge 1.20.1 version of the library-bridge wiring. Upstream's only bridge here is Forestry's, which stays off on 1.20.1
 * ({@link org.kylepitcock.legacyconnector.compat.forestry.ForestryBridge}), so there is nothing to wire.
 */
public final class LibraryCompat {
    private LibraryCompat() {}

    public static void init(IEventBus modBus) {}
}
