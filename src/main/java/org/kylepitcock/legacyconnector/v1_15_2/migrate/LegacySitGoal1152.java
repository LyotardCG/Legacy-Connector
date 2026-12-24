package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;

/**
 * Minecraft 1.15's {@code SitGoal} (1.16: {@code SitWhenOrderedToGoal}, which reads the mob's "ordered to sit" state): the goal a tamed mob's code
 * told to sit or stand ({@code wantToSit}); that order is now the mob's own state, so the call sets it.
 */
public class LegacySitGoal1152 extends SitWhenOrderedToGoal {
    private final TamableAnimal tamable;

    public LegacySitGoal1152(TamableAnimal mob) {
        super(mob);
        this.tamable = mob;
    }

    /** 1.15 {@code wantToSit(sit)}: the mob is ordered to sit (or to stand). */
    public void wantToSit(boolean sit) {
        tamable.setOrderedToSit(sit);
    }
}
