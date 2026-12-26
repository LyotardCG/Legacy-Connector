package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The melee goal's attack timer, a protected field up to 1.15 that mods' own goals read and set. */
@Mixin(MeleeAttackGoal.class)
public interface MeleeAttackTimeAccess {
    @Accessor("ticksUntilNextAttack")
    int legacyconnector$ticksUntilNextAttack();

    @Accessor("ticksUntilNextAttack")
    void legacyconnector$setTicksUntilNextAttack(int ticks);
}
