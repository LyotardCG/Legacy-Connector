package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Forge 36's context of a player acting on an entity. */
public class TargetContext extends PlayerContext {
    private final Entity target;

    public TargetContext(Player player, Entity entity) {
        super(player);
        this.target = entity;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(ContextKey<T> key) {
        return key.equals(ContextKeys.TARGET) ? (T) target : super.get(key);
    }

    @Override
    protected boolean covers(ContextKey<?> key) {
        return key.equals(ContextKeys.TARGET);
    }

    @Override
    public boolean has(ContextKey<?> key) {
        return target != null && covers(key) || super.has(key);
    }
}
