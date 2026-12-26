package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * A game event is itself and no other, as in 1.20.1. The 1.21.1 record holds nothing but its radius, so all events with the usual 16 blocks were equal: a mod's
 * {@code Set.of(GameEvent.STEP, GameEvent.SWIM)} threw "duplicate element", and a set or map of events matched every one of them. The game itself handles
 * events through their registry holders and its registry compares by identity.
 */
@Mixin(GameEvent.class)
public abstract class GameEventIdentityMixin {
    /**
     * @author Legacy Connector
     * @reason identity instead of the record's radius
     */
    @Overwrite
    public final boolean equals(Object other) {
        return (Object) this == other;
    }

    /**
     * @author Legacy Connector
     * @reason goes with equals
     */
    @Overwrite
    public final int hashCode() {
        return System.identityHashCode(this);
    }
}
