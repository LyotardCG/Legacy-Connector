package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A mob's goal selectors: legacy AI tasks added to a modern mob's view become goals there. */
@Mixin(Mob.class)
public interface MobGoalsAccess {
    @Accessor("goalSelector") GoalSelector legacyconnector$goals();

    @Accessor("targetSelector") GoalSelector legacyconnector$targets();

    /** Forge 1.20.1 port: the saved lead, whose holder the game looks for in the mob's next ticks. */
    @Accessor("leashInfoTag")
    net.minecraft.nbt.CompoundTag legacyconnector$leashInfoTag();

    @Accessor("leashInfoTag")
    void legacyconnector$leashInfoTag(net.minecraft.nbt.CompoundTag tag);

    @Invoker("restoreLeashFromSave")
    void legacyconnector$findLeashHolder();
}
