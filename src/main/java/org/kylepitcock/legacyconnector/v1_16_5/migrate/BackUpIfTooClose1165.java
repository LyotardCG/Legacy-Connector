package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.common.collect.ImmutableMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;

/**
 * Minecraft 1.16's {@code BackUpIfTooClose} (a mob strafing back from an attack target that comes too close), a {@code Behavior} subclass until
 * 1.19.3 turned it into a factory of one-shot behaviours: a mod's own subclass extends this (forward stage A1 renames the class here), and its
 * overrides of {@code checkExtraStartConditions} and {@code start} take effect as in 1.16.
 */
public class BackUpIfTooClose1165<E extends Mob> extends Behavior<E> {
    private final int tooCloseDistance;
    private final float strafeSpeed;

    public BackUpIfTooClose1165(int tooCloseDistance, float strafeSpeed) {
        super(ImmutableMap.of(MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT, MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED,
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES, MemoryStatus.VALUE_PRESENT));
        this.tooCloseDistance = tooCloseDistance;
        this.strafeSpeed = strafeSpeed;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E mob) {
        return isTargetVisible(mob) && isTargetTooClose(mob);
    }

    @Override
    protected void start(ServerLevel level, E mob, long gameTime) {
        mob.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(getTarget(mob), true));
        mob.getMoveControl().strafe(-strafeSpeed, 0.0F);
        mob.setYRot(Mth.rotateIfNecessary(mob.getYRot(), mob.yHeadRot, 0.0F));
    }

    private boolean isTargetVisible(E mob) {
        return mob.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES).map(NearestVisibleLivingEntities.class::cast)
                .map(visible -> visible.contains(getTarget(mob))).orElse(false);
    }

    private boolean isTargetTooClose(E mob) {
        return getTarget(mob).closerThan(mob, tooCloseDistance);
    }

    private LivingEntity getTarget(E mob) {
        return mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).get();
    }
}
