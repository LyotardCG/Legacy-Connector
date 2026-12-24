package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Forge 36's context of one player. */
public class PlayerContext extends Context {
    private final Player player;

    public PlayerContext(Player player) {
        this.player = player;
    }

    @Override
    public Level getWorld() {
        return player.level();
    }

    @Override
    public Player getPlayer() {
        return player;
    }
}
