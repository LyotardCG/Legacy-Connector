package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PortalWait1201;
import org.spongepowered.asm.mixin.Mixin;

/** 1.20.1's {@code Entity.getPortalWaitTime()}, put back with 1.21.1's answer ({@link PortalWait1201}). Applied before mods' mixins. */
@Mixin(value = Entity.class, priority = 100)
public abstract class EntityPortalWaitMixin implements PortalWait1201.Waits {
    @Override
    public int getPortalWaitTime() {
        return PortalWait1201.base((Entity) (Object) this);
    }
}
