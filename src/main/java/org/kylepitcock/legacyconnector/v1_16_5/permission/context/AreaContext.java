package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Forge 36's context of a player acting on an area. */
public class AreaContext extends PlayerContext {
    private final AABB area;

    public AreaContext(Player player, AABB area) {
        super(player);
        this.area = area;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(ContextKey<T> key) {
        return key.equals(ContextKeys.AREA) ? (T) area : super.get(key);
    }

    @Override
    protected boolean covers(ContextKey<?> key) {
        return key.equals(ContextKeys.AREA);
    }

    @Override
    public boolean has(ContextKey<?> key) {
        return area != null && covers(key) || super.has(key);
    }
}
