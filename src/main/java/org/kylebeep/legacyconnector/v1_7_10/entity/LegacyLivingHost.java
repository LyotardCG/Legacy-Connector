package org.kylebeep.legacyconnector.v1_7_10.entity;

import net.minecraft.world.damagesource.DamageSource;

/** Extra super-calls for hosts of legacy living entities. */
public interface LegacyLivingHost extends LegacyHost {
    void mcc$superAiStep();

    void mcc$superDie(DamageSource source);

    /** Vanilla equipment drops for the death being processed. */
    void mcc$superDropEquipment();

    void mcc$superSetTarget(net.minecraft.world.entity.LivingEntity target);

    /** Vanilla damage application after armour and absorption (LivingEntity.actuallyHurt). */
    void mcc$superActuallyHurt(DamageSource source, float amount);

    /** The armour attribute value (LivingEntity.getArmorValue), what the legacy base getTotalArmorValue reads. */
    int mcc$superArmorValue();

    /** One tick of the arm's swing (LivingEntity.updateSwingTime), which only the modern game's own monsters and players call. */
    default void mcc$superSwing() {}

    /** Vanilla movement for one tick (LivingEntity.travel). */
    void mcc$superTravel(float strafe, float forward);

    /** Vanilla push of an entity this one touches (LivingEntity.doPush). */
    void mcc$superDoPush(net.minecraft.world.entity.Entity other);

    /** Vanilla damage reduction by Resistance and enchantments (LivingEntity.getDamageAfterMagicAbsorb). */
    float mcc$superMagicAbsorb(DamageSource source, float amount);

    /** Vanilla air loss under water (LivingEntity.decreaseAirSupply). */
    int mcc$superDecreaseAirSupply(int air);

    /** Vanilla change of health (LivingEntity.setHealth). */
    void mcc$superSetHealth(float health);

    /** Vanilla healing with its event (LivingEntity.heal). */
    void mcc$superHeal(float amount);

    /** Stores who hurt the entity (LivingEntity.setLastHurtByMob), without asking the mod's setRevengeTarget again. */
    void mcc$superLastHurtByMob(net.minecraft.world.entity.LivingEntity attacker);

    /** Vanilla tick while dead (LivingEntity.tickDeath). */
    void mcc$superTickDeath();
}
