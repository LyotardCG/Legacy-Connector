package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** {@code positionRider(rider, move)}, public until 1.16 and protected now. */
@Mixin(Entity.class)
public interface EntityPositionRiderInvoker {
    @Invoker("positionRider")
    void legacyconnector$positionRider(Entity rider, Entity.MoveFunction move);
}
