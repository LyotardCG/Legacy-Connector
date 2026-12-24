package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.common.collect.ImmutableMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

/**
 * 1.18.2's door behavior of villagers and other door-using mobs ({@code new InteractWithDoor()}, a {@code Behavior} with a path and the doors to
 * close as entry conditions), given out by 1.21.1's {@code InteractWithDoor.create()} when a legacy mixin applied to that class: its start runs the
 * put-back 1.18.2 {@code start} (InteractWithDoorLegacy1182Mixin), so the mod's hooks there run with the locals they capture.
 */
public final class LegacyInteractWithDoor1182 extends Behavior<LivingEntity> {
    private final LegacyDoorBehavior1182 door;

    public LegacyInteractWithDoor1182(LegacyDoorBehavior1182 door) {
        super(ImmutableMap.of(MemoryModuleType.PATH, MemoryStatus.VALUE_PRESENT, MemoryModuleType.DOORS_TO_CLOSE, MemoryStatus.REGISTERED));
        this.door = door;
    }

    /** A mod's call of 1.18.2's public {@code InteractWithDoor.closeDoorsThatIHaveOpenedOrPassedThrough(level, entity, previous, next)} (mc-calls row). */
    public static void closeDoorsThatIHaveOpenedOrPassedThrough(ServerLevel level, LivingEntity entity, net.minecraft.world.level.pathfinder.Node previous,
            net.minecraft.world.level.pathfinder.Node next) {
        org.kylepitcock.legacyconnector.mixin.InteractWithDoorLegacyAccess.legacyconnector$closeDoors(level, entity, previous, next);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity entity) {
        return door.legacyconnector$canStart(level, entity);
    }

    @Override
    protected void start(ServerLevel level, LivingEntity entity, long time) {
        door.legacyconnector$start(level, entity, time);
    }
}
