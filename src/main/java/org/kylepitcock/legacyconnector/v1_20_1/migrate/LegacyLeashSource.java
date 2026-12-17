package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.player.Player;

/** Implemented by a mod mob class that overrides 1.20.1's {@code Mob.canBeLeashed(Player)} (1.21.1 asks {@code canBeLeashed()} without a player). */
public interface LegacyLeashSource {
    boolean canBeLeashed(Player player);
}
