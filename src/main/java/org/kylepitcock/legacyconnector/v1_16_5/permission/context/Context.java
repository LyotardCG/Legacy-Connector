package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Forge 36's base permission context: a map of keyed values. */
public class Context implements IContext {
    private Map<ContextKey<?>, Object> map;

    @Override
    public Level getWorld() {
        return null;
    }

    @Override
    public Player getPlayer() {
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(ContextKey<T> key) {
        return map == null || map.isEmpty() ? null : (T) map.get(key);
    }

    @Override
    public boolean has(ContextKey<?> key) {
        return map != null && !map.isEmpty() && map.containsKey(key);
    }

    protected boolean covers(ContextKey<?> key) {
        return false;
    }

    public <T> Context set(ContextKey<T> key, T obj) {
        if (covers(key)) return this;
        if (map == null) map = new HashMap<>();
        map.put(key, obj);
        return this;
    }
}
