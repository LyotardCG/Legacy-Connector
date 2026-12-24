package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

import net.minecraft.world.level.Level;

/** Forge 36's context of a world without a player. */
public class WorldContext extends Context {
    private final Level world;

    public WorldContext(Level world) {
        this.world = world;
    }

    @Override
    public Level getWorld() {
        return world;
    }
}
