package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.InteractWithDoor;
import net.minecraft.world.level.pathfinder.Node;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * The put-back 1.18.2 {@code closeDoorsThatIHaveOpenedOrPassedThrough(level, entity, previous, next)} (InteractWithDoorLegacy1182Mixin; private there:
 * Mixin adds no other static), for mods' calls of the public original (mc-calls row to LegacyInteractWithDoor1182), so their hooks of it still run.
 */
@Mixin(InteractWithDoor.class)
public interface InteractWithDoorLegacyAccess {
    @Invoker("closeDoorsThatIHaveOpenedOrPassedThrough")
    static void legacyconnector$closeDoors(ServerLevel level, LivingEntity entity, Node previous, Node next) {
        throw new AssertionError();
    }
}
