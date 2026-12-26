package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityFlyHelper;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Animals1122;

/** A mod's animal or golem that extends one of the game's keeps what 1.12.2's class did (values read from 1.12.2's bytecode). */
class Animals1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static void values(Class<? extends EntityLiving> type, double health, double speed) throws ReflectiveOperationException {
        var mob = HostedMob1122.of(type);
        assertEquals(health, mob.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getBaseValue(), type.getSimpleName());
        assertEquals(speed, mob.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getBaseValue(), type.getSimpleName());
    }

    @Test
    void baseValues() throws ReflectiveOperationException {
        values(Animals1122.Cow.class, 10.0, 0.20000000298023224);
        values(Animals1122.Mooshroom.class, 10.0, 0.20000000298023224);
        values(Animals1122.Pig.class, 10.0, 0.25);
        values(Animals1122.Sheep.class, 8.0, 0.23000000417232513);
        values(Animals1122.Chicken.class, 4.0, 0.25);
        values(Animals1122.Wolf.class, 8.0, 0.30000001192092896);
        values(Animals1122.Ocelot.class, 10.0, 0.30000001192092896);
        values(Animals1122.PolarBear.class, 30.0, 0.25);
        values(Animals1122.IronGolem.class, 100.0, 0.25);
        values(Animals1122.Snowman.class, 4.0, 0.20000000298023224);
        values(Animals1122.Rabbit.class, 3.0, 0.30000001192092896);
        values(Animals1122.Parrot.class, 6.0, 0.20000000298023224);
        assertEquals(10.0, HostedMob1122.of(Animals1122.Squid.class).getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getBaseValue());
        assertEquals(0.4000000059604645, HostedMob1122.of(Animals1122.Parrot.class).getEntityAttribute(SharedMonsterAttributes.FLYING_SPEED).getBaseValue());
        assertEquals(1.0, HostedMob1122.of(Animals1122.IronGolem.class).getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).getBaseValue());
    }

    private static void tasks(Class<? extends EntityLiving> type, List<Integer> tasks, List<Integer> targets) throws ReflectiveOperationException {
        var mob = HostedMob1122.of(type);
        assertEquals(tasks, legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(mob.tasks).stream().map(e -> e.priority).sorted().toList(), type.getSimpleName());
        assertEquals(targets, legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(mob.targetTasks).stream().map(e -> e.priority).sorted().toList(), type.getSimpleName() + "'s targets");
    }

    @Test
    void whatTheyDoAllDay() throws ReflectiveOperationException {
        tasks(Animals1122.Cow.class, List.of(0, 1, 2, 3, 4, 5, 6, 7), List.of());
        tasks(Animals1122.Pig.class, List.of(0, 1, 3, 4, 4, 5, 6, 7, 8), List.of());
        tasks(Animals1122.Sheep.class, List.of(0, 1, 2, 3, 4, 5, 6, 7, 8), List.of());
        tasks(Animals1122.Chicken.class, List.of(0, 1, 2, 3, 4, 5, 6, 7), List.of());
        tasks(Animals1122.Wolf.class, List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 10), List.of(1, 2, 3, 4, 5));
        tasks(Animals1122.Ocelot.class, List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11), List.of(1));
        tasks(Animals1122.PolarBear.class, List.of(0, 1, 1, 4, 5, 6, 7), List.of(1, 2));
        tasks(Animals1122.IronGolem.class, List.of(1, 2, 3, 4, 5, 6, 7, 8), List.of(1, 2, 3));
        tasks(Animals1122.Snowman.class, List.of(1, 2, 3, 4), List.of(1));
        tasks(Animals1122.Squid.class, List.of(0), List.of());
        tasks(Animals1122.Rabbit.class, List.of(1, 1, 2, 3, 3, 3, 4, 4, 4, 5, 6, 11), List.of());
        tasks(Animals1122.Parrot.class, List.of(0, 0, 1, 2, 2, 2, 3, 3), List.of());
    }

    @Test
    void aTamedWolfHasTwentyHealthAndBitesHarder() throws ReflectiveOperationException {
        var wolf = HostedMob1122.of(Animals1122.Wolf.class);
        assertEquals(4.0, wolf.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue(), "2, but the constructor calls setTamed(false)");
        wolf.setTamed(true);
        assertEquals(20.0, wolf.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getBaseValue());
        assertEquals(4.0, wolf.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue());
        wolf.setTamed(false);
        assertEquals(8.0, wolf.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getBaseValue());
        assertEquals(4.0, wolf.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue(), "4 either way, as in 1.12.2");
    }

    @Test
    void aBoostRunsToItsEnd() throws ReflectiveOperationException {
        var pig = HostedMob1122.of(Animals1122.Pig.class);
        assertTrue(pig.boost());
        assertFalse(pig.boost());
    }

    @Test
    void theKillerRabbitFightsAndTheOthersRun() throws ReflectiveOperationException {
        var rabbit = HostedMob1122.of(Animals1122.Rabbit.class);
        rabbit.setRabbitType(99);
        assertEquals(99, rabbit.getRabbitType());
        assertEquals(8.0, rabbit.getEntityAttribute(SharedMonsterAttributes.ARMOR).getBaseValue());
        assertEquals(List.of(1, 2, 2), legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(rabbit.targetTasks).stream().map(e -> e.priority).sorted().toList());
        assertTrue(rabbit.isBreedingItem(new ItemStack(Items.CARROT)));
        assertTrue(rabbit.isBreedingItem(new ItemStack(Item.getItemFromBlock(Blocks.YELLOW_FLOWER))));
        assertFalse(rabbit.isBreedingItem(new ItemStack(Items.WHEAT)));
    }

    @Test
    void aParrotFlies() throws ReflectiveOperationException {
        assertInstanceOf(EntityFlyHelper.class, HostedMob1122.of(Animals1122.Parrot.class).getMoveHelper());
    }

    /** The first bear of a group is grown, those that follow are cubs. */
    @Test
    void bearsComeWithCubs() throws ReflectiveOperationException {
        var parent = HostedMob1122.of(Animals1122.PolarBear.class);
        var group = parent.onInitialSpawn(null, null);
        assertFalse(parent.isChild());
        var cub = HostedMob1122.of(Animals1122.PolarBear.class);
        assertSame(group, cub.onInitialSpawn(null, group));
        assertTrue(cub.isChild());
    }

    /** The client's half of a golem's blow and rose. */
    @Test
    void aGolemShowsWhatTheServerTells() throws ReflectiveOperationException {
        var golem = HostedMob1122.of(Animals1122.IronGolem.class);
        golem.handleStatusUpdate((byte) 4);
        assertEquals(10, golem.getAttackTimer());
        golem.handleStatusUpdate((byte) 11);
        assertEquals(400, golem.getHoldRoseTick());
        golem.handleStatusUpdate((byte) 34);
        assertEquals(0, golem.getHoldRoseTick());
    }

    /** The meats the game's own items are marked as in 1.12.2's Item.registerItems: only those are a wolf's food. */
    @Test
    void theGamesMeatIsAWolfsFood() throws ReflectiveOperationException {
        var wolf = HostedMob1122.of(Animals1122.Wolf.class);
        for (var meat : List.of("porkchop", "cooked_porkchop", "beef", "cooked_beef", "chicken", "cooked_chicken", "rabbit", "cooked_rabbit", "mutton",
                "cooked_mutton", "rotten_flesh")) {
            assertTrue(wolf.isBreedingItem(vanilla(meat)), meat);
        }
        for (var other : List.of("bread", "spider_eye", "fish", "bone")) assertFalse(wolf.isBreedingItem(vanilla(other)), other);
    }

    private static legacyconnector.v1_12_2.net.minecraft.item.ItemStack vanilla(String name) {
        var item = legacyconnector.v1_12_2.net.minecraft.item.Item.getByNameOrId("minecraft:" + name);
        assertNotNull(item, name);
        return new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(item);
    }
}
