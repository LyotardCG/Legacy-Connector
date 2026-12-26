package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.village.VillageCollection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;

/** The villagers of a mod make villages of the wooden doors around them, as 1.7.10's village search did. */
class DoorVillages1710Test {
    private GridWorld1710 world;
    private VillageCollection villages;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void grid() throws Exception {
        world = Allocated.of(GridWorld1710.class).reset();
        world.rand = new Random(1);
        world.time = 1000;
        world.roofedFrom = 1;
        villages = new VillageCollection(world);
    }

    /** A door in the west wall of a house: open sky west of it, the roof from the next block on. */
    private void door(int x, int z) {
        world.setBlock(x, 64, z, Blocks.wooden_door, 0, 3);
        world.setBlock(x, 65, z, Blocks.wooden_door, 8, 3);
    }

    private void tick() {
        world.time++;
        villages.tick();
    }

    @Test
    void aDoorNearAVillagerBecomesAVillage() {
        door(0, 0);
        assertNull(villages.findNearestVillage(0, 64, 0, 32));
        villages.addVillagerPosition(3, 64, 3);
        tick();
        var village = villages.findNearestVillage(0, 64, 0, 32);
        assertNotNull(village);
        assertEquals(1, village.getNumVillageDoors(), "both halves are one door");
        assertEquals(32, village.getVillageRadius());
        var info = village.getVillageDoorInfoList().get(0);
        assertEquals(64, info.posY);
        assertEquals(2, info.insideDirectionX, "the roofed side is the inside");
        assertEquals(0, info.insideDirectionZ);
    }

    @Test
    void aDoorWithoutAnInsideIsNone() {
        world.roofedFrom = Integer.MAX_VALUE;
        door(0, 0);
        villages.addVillagerPosition(3, 64, 3);
        tick();
        assertNull(villages.findNearestVillage(0, 64, 0, 32));
    }

    @Test
    void doorsNearbyJoinTheVillage() {
        door(0, 0);
        door(0, 6);
        villages.addVillagerPosition(3, 64, 3);
        villages.addVillagerPosition(3, 64, 3);
        tick();
        assertEquals(1, villages.getVillageList().size());
        assertEquals(2, villages.getVillageList().get(0).getNumVillageDoors());
        assertEquals(3, villages.getVillageList().get(0).getCenter().posZ);
    }

    @Test
    void aVillageEndsWithItsDoorsOrWithoutItsVillagers() {
        door(0, 0);
        villages.addVillagerPosition(3, 64, 3);
        tick();
        world.time += 1000;
        villages.addVillagerPosition(3, 64, 3);
        tick();
        world.time += 1000;
        tick();
        assertEquals(1, villages.getVillageList().size(), "a villager was there in between");
        world.time += 1201;
        tick();
        assertTrue(villages.getVillageList().isEmpty(), "nobody for a minute");
        villages.addVillagerPosition(3, 64, 3);
        tick();
        assertEquals(1, villages.getVillageList().size());
        world.setBlockToAir(0, 64, 0);
        tick();
        assertTrue(villages.getVillageList().isEmpty(), "the door is gone");
    }

    @Test
    void villagesAreSaved() {
        door(0, 0);
        villages.addVillagerPosition(3, 64, 3);
        tick();
        villages.getVillageList().get(0).setReputationForPlayer("Alex", -7);
        var tag = new NBTTagCompound();
        villages.writeToNBT(tag);
        var back = new VillageCollection("villages");
        back.readFromNBT(tag);
        back.func_82566_a(world);
        assertEquals(-7, back.findNearestVillage(0, 64, 0, 32).getReputationForPlayer("Alex"));
        assertEquals(1, back.getVillageList().get(0).getNumVillageDoors());
    }
}
