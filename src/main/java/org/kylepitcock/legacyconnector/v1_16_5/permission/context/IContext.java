package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Forge 36's permission context: the world and player a check is about, and extra keyed values. */
public interface IContext {
    Level getWorld();

    Player getPlayer();

    <T> T get(ContextKey<T> key);

    boolean has(ContextKey<?> key);
}
