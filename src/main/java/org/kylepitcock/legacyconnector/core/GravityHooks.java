package org.kylepitcock.legacyconnector.core;

import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.kylepitcock.legacyconnector.v1_7_10.compat.fiskheroes.FiskHeroesHooks;

/**
 * Coremod hook site (generic, {@code CoremodSites.GRAVITY}): 1.7.10 and 1.12.2 coremods that changed the gravity constant of an entity's movement
 * are called here. Without the hook list: MOD-SPECIFIC COMPAT (Fisk's Superheroes): its coremod scaled the gravity constant of every entity
 * with {@code ASMHooks.getEntityGravity}. 1.21.1 asks {@code Entity.getGravity()}; 1.20.1 has the constant in each entity's own movement.
 */
public final class GravityHooks {
    private GravityHooks() {}

    /** The gravity (positive, blocks per tick squared) after the hooks; {@code gravity} itself without any. */
    public static double apply(Entity entity, double gravity) {
        double scaled = CoremodSites.GRAVITY.listed() ? CoremodSites.gravity(entity, gravity) : FiskHeroesHooks.gravity(entity, gravity);
        // the constants themselves (hooks that stand in for 0.08, 0.04, 0.05)
        if (CoremodSites.gravityConstantListed()) scaled = CoremodSites.gravityConstant(entity, scaled);
        if (CoremodSites1122.gravityConstantListed()) scaled = CoremodSites1122.gravityConstant(entity, scaled);
        return scaled;
    }
}
