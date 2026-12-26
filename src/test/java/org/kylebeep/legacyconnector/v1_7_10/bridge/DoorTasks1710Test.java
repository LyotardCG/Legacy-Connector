package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIMoveIndoors;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIMoveThroughVillage;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIRestrictOpenDoor;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.village.VillageCollection;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.DoorWalker1710;
import testmod1710.GridWorld1710;

/** The three tasks that send 1.7.10's creatures to the doors of a village. The doors stand in west walls: the inside is two blocks east. */
class DoorTasks1710Test {
    private GridWorld1710 world;
    private VillageCollection villages;
    private DoorWalker1710 mob;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void village() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
        world.rand = new Random(1);
        world.time = 1000;
        world.roofedFrom = 1;
        Allocated.set(world, World.class, "mcc$provider", new legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface());
        villages = new VillageCollection(world);
        Allocated.set(world, World.class, "mcc$villages", villages);
        door(0, 0);
        door(0, 6);
        villages.addVillagerPosition(3, 64, 3);
        villages.addVillagerPosition(3, 64, 3);
        world.time++;
        villages.tick();
        assertEquals(2, villages.getVillageList().get(0).getNumVillageDoors());
        mob = Allocated.of(DoorWalker1710.class).at(world, -4.5, 64, 0.5);
    }

    private void door(int x, int z) {
        world.setBlock(x, 64, z, Blocks.wooden_door, 0, 3);
        world.setBlock(x, 65, z, Blocks.wooden_door, 8, 3);
    }

    @Test
    void atNightTheyGoInside() {
        var task = new EntityAIMoveIndoors(mob);
        assertEquals(1, task.getMutexBits());
        world.day = true;
        world.storm = true;
        assertTrue(task.shouldExecute(), "rain");
        world.storm = false;
        world.day = false;
        assertTrue(task.shouldExecute(), "night");
        task.startExecuting();
        assertEquals(List.of("walk 2.5 64.0 0.5 1.0"), mob.navigator.log);
        assertTrue(task.continueExecuting());
        mob.navigator.done = true;
        assertFalse(task.continueExecuting());
        task.resetTask();
        mob.at(world, 2.5, 64, 0.5);
        assertFalse(task.shouldExecute(), "it is inside");
        World.mcc$get$provider(world).hasNoSky = true;
        assertFalse(new EntityAIMoveIndoors(mob).shouldExecute(), "no sky, no night");
    }

    @Test
    void insideAtNightDoorsStayShut() {
        var task = new EntityAIRestrictOpenDoor(mob);
        world.day = false;
        assertFalse(task.shouldExecute(), "outside");
        mob.at(world, 2.5, 64, 0.5);
        assertTrue(task.shouldExecute());
        task.startExecuting();
        assertFalse(mob.navigator.breaks);
        assertEquals(List.of("enter false"), mob.navigator.log);
        var door = villages.getVillageList().get(0).findNearestDoor(2, 64, 0);
        task.updateTask();
        assertEquals(1, door.getDoorOpeningRestrictionCounter());
        assertTrue(task.continueExecuting());
        mob.at(world, -1.5, 64, 0.5);
        assertFalse(task.continueExecuting(), "it left through the door");
        mob.at(world, 2.5, 64, 0.5);
        world.day = true;
        assertFalse(task.continueExecuting(), "morning");
        task.resetTask();
        assertTrue(mob.navigator.breaks);
        assertFalse(task.shouldExecute(), "day");
    }

    @Test
    void theyWalkFromDoorToDoor() {
        var task = new EntityAIMoveThroughVillage(mob, 0.7, true);
        world.day = true;
        assertFalse(task.shouldExecute(), "only at night");
        world.day = false;
        assertTrue(task.shouldExecute());
        task.startExecuting();
        assertEquals(List.of("path 0.0 64.0 0.0 doors false", "follow 0.7"), mob.navigator.log);
        assertTrue(mob.navigator.breaks, "as it was");
        mob.at(world, 0.5, 64, 0.5);
        assertFalse(task.continueExecuting(), "there");
        task.resetTask();
        mob.navigator.log.clear();
        assertTrue(task.shouldExecute());
        assertEquals("path 0.0 64.0 6.0 doors false", mob.navigator.log.get(0), "the other door next");
    }
}
