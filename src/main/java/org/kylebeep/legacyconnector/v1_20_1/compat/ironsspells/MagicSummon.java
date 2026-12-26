package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import io.redspace.ironsspellbooks.effect.SummonTimer;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Stands in for {@code MagicSummon} of 1.20.1, the old name of {@link IMagicSummon}, with what its earlier versions declared. */
public interface MagicSummon extends IMagicSummon {
    @Override
    void onUnSummon();

    /** Earlier add-ons implement this type of it only; the native mod asks for the entity, and javac's bridge leads here. */
    @Override
    default LivingEntity getSummoner() {
        return IMagicSummon.super.getSummoner() instanceof LivingEntity living ? living : null;
    }

    /** Earlier versions handed over the timer effect; the summon knows it itself. */
    default void onRemovedHelper(Entity entity, SummonTimer timer) {
        onRemovedHelper(entity);
    }
}
