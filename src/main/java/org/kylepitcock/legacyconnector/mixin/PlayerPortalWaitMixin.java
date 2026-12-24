package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PortalWait1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code Player.getPortalWaitTime()} (an override in 1.20.1, so a mod's mixin of it targets {@code Player}), put back with 1.21.1's answer
 * ({@link PortalWait1201}). Applied before mods' mixins.
 */
@Mixin(value = Player.class, priority = 100)
public abstract class PlayerPortalWaitMixin {
    public int getPortalWaitTime() {
        return PortalWait1201.base((Player) (Object) this);
    }
}
