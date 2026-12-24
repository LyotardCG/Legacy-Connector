package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.GoToTargetLocation;
import net.minecraft.world.entity.ai.behavior.LocateHidingPlace;
import net.minecraft.world.entity.ai.behavior.MoveToSkySeeingSpot;
import net.minecraft.world.entity.ai.behavior.PoiCompetitorScan;
import net.minecraft.world.entity.ai.behavior.VillageBoundRandomStroll;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.raid.Raid;

/**
 * Forward stage C, round 10 (entity-ai): brain behaviors that were classes up to 1.19.2 and became factories in 1.19.3, where the factory needs
 * more than the constructor's arguments ({@code forward/1.19.2/mc-calls.tsv}, block {@code r10-entity-ai}). The raid ones are 1.19.2's subclasses
 * with their start condition, built as 1.21.1's villager raid package builds them.
 */
public final class Behaviors1192 {
    private Behaviors1192() {
    }

    /** {@code new PoiCompetitorScan(profession)}: 1.19.3 reads the villager's own profession (the one a villager's package was built with). */
    public static BehaviorControl<Villager> poiCompetitorScan(VillagerProfession profession) {
        return PoiCompetitorScan.create();
    }

    /** {@code new GoOutsideToCelebrate(speed)}: walk to a spot under the open sky once the raid at the villager is won. */
    public static BehaviorControl<LivingEntity> goOutsideToCelebrate(float speed) {
        return BehaviorBuilder.sequence(BehaviorBuilder.triggerIf(Behaviors1192::raidWon), MoveToSkySeeingSpot.create(speed));
    }

    /** {@code new VictoryStroll(speed)}: stroll around the village once the raid is won. */
    public static BehaviorControl<PathfinderMob> victoryStroll(float speed) {
        return BehaviorBuilder.sequence(BehaviorBuilder.triggerIf(Behaviors1192::raidWon), VillageBoundRandomStroll.create(speed));
    }

    /** {@code new LocateHidingPlaceDuringRaid(radius, speed)}: find a hiding place (within one block) while a raid is going on. */
    public static BehaviorControl<LivingEntity> locateHidingPlaceDuringRaid(int radius, float speed) {
        return BehaviorBuilder.sequence(BehaviorBuilder.triggerIf(Behaviors1192::raidActive), LocateHidingPlace.create(radius, speed, 1));
    }

    /** {@code new GoToCelebrateLocation(closeEnough, speed)}: walk to the remembered celebrate location (piglins). */
    public static <E extends Mob> BehaviorControl<E> goToCelebrateLocation(int closeEnough, float speed) {
        return GoToTargetLocation.create(MemoryModuleType.CELEBRATE_LOCATION, closeEnough, speed);
    }

    static boolean raidWon(ServerLevel level, LivingEntity entity) {
        Raid raid = level.getRaidAt(entity.blockPosition());
        return raid != null && raid.isVictory();
    }

    static boolean raidActive(ServerLevel level, LivingEntity entity) {
        Raid raid = level.getRaidAt(entity.blockPosition());
        return raid != null && raid.isActive() && !raid.isVictory() && !raid.isLoss();
    }
}
