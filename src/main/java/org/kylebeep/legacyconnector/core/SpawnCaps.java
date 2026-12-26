package org.kylebeep.legacyconnector.core;

import java.util.function.IntSupplier;
import net.minecraft.world.entity.MobCategory;

/**
 * Mob caps a legacy mod changed. Its creature types hold the cap in a field ({@code EnumCreatureType.maxNumberOfCreature}) mods write by reflection;
 * the game reads {@link MobCategory}. A cap that still is the old game's own number leaves the game's (and other mods') cap alone.
 */
public final class SpawnCaps {
    private record Cap(IntSupplier legacy, int unchanged, Cap next) {}

    private static volatile Cap[] caps;

    private SpawnCaps() {}

    /** Follows a legacy type's cap; {@code unchanged} is the number the old game gave it. */
    public static synchronized void follow(MobCategory category, IntSupplier legacy, int unchanged) {
        Cap[] now = caps == null ? new Cap[MobCategory.values().length] : caps.clone();
        now[category.ordinal()] = new Cap(legacy, unchanged, now[category.ordinal()]);
        caps = now;
    }

    /** The cap the natural spawner uses. */
    public static int of(int category, int game) {
        Cap[] now = caps;
        if (now == null || category >= now.length) return game;
        for (Cap cap = now[category]; cap != null; cap = cap.next()) {
            int legacy = cap.legacy().getAsInt();
            if (legacy != cap.unchanged()) return Math.max(0, legacy);
        }
        return game;
    }
}
