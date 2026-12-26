package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Animals1710;
import testmod1710.Monsters1710;

/** A mod's animal, golem or villager that extends one of the game's keeps what 1.7.10's class did (values read from 1.7.10's bytecode). */
class Animals1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void nothingDropped() {
        Animals1710.DROPS.clear();
    }

    private static void values(Class<? extends EntityLiving> type, double health, double speed) throws ReflectiveOperationException {
        var mob = HostedMob1710.of(type);
        assertEquals(health, mob.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue(), type.getSimpleName());
        assertEquals(speed, mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getBaseValue(), type.getSimpleName());
    }

    @Test
    void baseValues() throws ReflectiveOperationException {
        values(Animals1710.Pig.class, 10.0, 0.25);
        values(Animals1710.Cow.class, 10.0, 0.20000000298023224);
        values(Animals1710.Sheep.class, 8.0, 0.23000000417232513);
        values(Animals1710.Chicken.class, 4.0, 0.25);
        values(Animals1710.Wolf.class, 8.0, 0.30000001192092896);
        values(Animals1710.Ocelot.class, 10.0, 0.30000001192092896);
        values(Animals1710.Snowman.class, 4.0, 0.20000000298023224);
        values(Animals1710.IronGolem.class, 100.0, 0.25);
        values(Animals1710.Villager.class, 20.0, 0.5);
        assertEquals(10.0, HostedMob1710.of(Animals1710.Squid.class).getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue());
    }

    private static void sounds(Class<? extends EntityLiving> type, String living, String hurt, String death) throws ReflectiveOperationException {
        var mob = HostedMob1710.of(type);
        assertEquals(java.util.Arrays.asList(living, hurt, death), java.util.Arrays.asList(mob.getLivingSound(), mob.getHurtSound(), mob.getDeathSound()));
    }

    @Test
    void sounds() throws ReflectiveOperationException {
        sounds(Animals1710.Pig.class, "mob.pig.say", "mob.pig.say", "mob.pig.death");
        sounds(Animals1710.Cow.class, "mob.cow.say", "mob.cow.hurt", "mob.cow.hurt");
        sounds(Animals1710.Sheep.class, "mob.sheep.say", "mob.sheep.say", "mob.sheep.say");
        sounds(Animals1710.Chicken.class, "mob.chicken.say", "mob.chicken.hurt", "mob.chicken.hurt");
        sounds(Animals1710.Horse.class, "mob.horse.idle", "mob.horse.hit", "mob.horse.death");
        sounds(Animals1710.Villager.class, "mob.villager.idle", "mob.villager.hit", "mob.villager.death");
        sounds(Animals1710.Squid.class, null, null, null);
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        horse.setHorseType(2);
        assertEquals("mob.horse.donkey.idle", horse.getLivingSound());
        horse.setHorseType(3);
        assertEquals("mob.horse.zombie.hit", horse.getHurtSound());
        horse.setHorseType(4);
        assertEquals("mob.horse.skeleton.death", horse.getDeathSound());
    }

    @Test
    void aTamedWolfHasTwentyHealth() throws ReflectiveOperationException {
        var wolf = HostedMob1710.of(Animals1710.Wolf.class);
        wolf.setTamed(true);
        assertEquals(20.0, wolf.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue());
        wolf.setTamed(false);
        assertEquals(8.0, wolf.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue());
    }

    private static Set<Item> drops(EntityLiving mob) {
        Animals1710.DROPS.clear();
        for (int i = 0; i < 200; i++) mob.dropFewItems(true, 0);
        return Set.copyOf(Animals1710.DROPS);
    }

    @Test
    void drops() throws ReflectiveOperationException {
        assertEquals(Set.of(Items.porkchop), drops(HostedMob1710.of(Animals1710.Pig.class)));
        assertEquals(Set.of(Items.leather, Items.beef), drops(HostedMob1710.of(Animals1710.Cow.class)));
        assertEquals(Set.of(Items.feather, Items.chicken), drops(HostedMob1710.of(Animals1710.Chicken.class)));
        assertEquals(Set.of(), drops(HostedMob1710.of(Animals1710.Ocelot.class)));
        assertEquals(Set.of(Items.dye), drops(HostedMob1710.of(Animals1710.Squid.class)));
        assertEquals(Set.of(Items.snowball), drops(HostedMob1710.of(Animals1710.Snowman.class)));
        assertEquals(Set.of(), drops(HostedMob1710.of(Animals1710.Villager.class)));
        var sheep = HostedMob1710.of(Animals1710.Sheep.class);
        assertEquals(Set.of(Item.getItemFromBlock(Blocks.wool)), drops(sheep));
        sheep.setSheared(true);
        assertEquals(Set.of(), drops(sheep));
        assertEquals(Set.of(Items.iron_ingot, Item.getItemFromBlock(Blocks.red_flower)), drops(HostedMob1710.of(Animals1710.IronGolem.class)));
        long iron = Animals1710.DROPS.stream().filter(i -> i == Items.iron_ingot).count();
        assertTrue(iron >= 600 && iron <= 1000, "3 to 5 each: " + iron);
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        assertEquals(Set.of(Items.leather), drops(horse));
        horse.setHorseType(3);
        assertEquals(Set.of(Items.rotten_flesh), drops(horse));
        horse.setHorseType(4);
        assertEquals(Set.of(Items.bone), drops(horse));
    }

    @Test
    void aChildIsHalfAsBig() throws ReflectiveOperationException {
        var cow = HostedMob1710.of(Animals1710.Cow.class);
        var host = HostedMob1710.host(cow);
        float width = host.width;
        cow.setGrowingAge(-24000);
        assertEquals(width / 2, host.width);
        cow.setGrowingAge(0);
        assertEquals(width, host.width);
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        horse.setGrowingAge(-12000);
        assertEquals(1.4F * 0.75F, HostedMob1710.host(horse).width, 1.0E-4F, "a foal grows bit by bit");
    }

    @Test
    void leads() throws ReflectiveOperationException {
        assertTrue(HostedMob1710.host(HostedMob1710.of(Animals1710.Cow.class)).canBeLeashed());
        assertFalse(HostedMob1710.host(HostedMob1710.of(Monsters1710.Zombie.class)).canBeLeashed());
        assertFalse(HostedMob1710.host(HostedMob1710.of(Animals1710.Villager.class)).canBeLeashed());
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        assertTrue(HostedMob1710.host(horse).canBeLeashed());
        horse.setHorseType(3);
        assertFalse(HostedMob1710.host(horse).canBeLeashed());
    }

    @Test
    void aSpawnedHorseRollsItsValues() throws ReflectiveOperationException {
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        var types = new HashSet<Integer>();
        for (int i = 0; i < 300; i++) {
            horse.onSpawnWithEgg(null);
            int type = horse.getHorseType();
            types.add(type);
            double health = horse.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue(), speed = horse.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getBaseValue();
            assertTrue(health >= 15.0 && health <= 30.0, "health " + health);
            assertEquals(horse.getMaxHealth(), horse.getHealth());
            if (type == 1) {
                assertEquals(0.17499999701976776, speed);
                assertEquals(0.5, horse.getHorseJumpStrength());
            } else {
                assertTrue(speed >= 0.1124 && speed <= 0.3376, "speed " + speed);
                assertTrue(horse.getHorseJumpStrength() >= 0.4 && horse.getHorseJumpStrength() <= 1.0001, "jump " + horse.getHorseJumpStrength());
            }
        }
        assertEquals(Set.of(0, 1), types);
        horse.onSpawnWithEgg(new EntityHorse.GroupData(4, 0));
        assertEquals(4, horse.getHorseType());
        assertEquals(15.0, horse.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue());
    }

    @Test
    void aHorseJumpsWithTheChargeOfItsRider() throws ReflectiveOperationException {
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        horse.setJumpPower(100);
        assertEquals(0.0F, horse.charge(), "not without a saddle");
        horse.setHorseSaddled(true);
        horse.setJumpPower(45);
        assertEquals(0.6F, horse.charge(), 1.0E-6F);
        assertTrue(horse.isRearing());
        assertTrue(horse.isMovementBlocked());
        horse.setJumpPower(90);
        assertEquals(1.0F, horse.charge());
    }

    @Test
    void sixBlocksDoNotHurtAHorse() throws ReflectiveOperationException {
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        horse.setPosition(0.5, -1000.0, 0.5); // under the world there is a floor to land on without any chunk
        horse.fall(6.0F);
        assertEquals(0, horse.hits);
        horse.fall(8.0F);
        assertEquals(1, horse.hits);
    }

    private static Animals1710.Horse tame(int type) throws ReflectiveOperationException {
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        horse.setHorseType(type);
        horse.setHorseTamed(true);
        horse.setHealth(horse.getMaxHealth());
        return horse;
    }

    @Test
    void horsesPairWithDonkeysAndMulesWithNobody() throws ReflectiveOperationException {
        assertTrue(tame(0).canMateWith(tame(1)));
        assertTrue(tame(0).canMateWith(tame(0)));
        assertFalse(tame(0).canMateWith(tame(2)));
        var wild = tame(0);
        wild.setHorseTamed(false);
        assertFalse(tame(0).canMateWith(wild));
    }

    @Test
    void aVillagerHasTheTasksAndTradesOfItsProfession() throws ReflectiveOperationException {
        var villager = HostedMob1710.of(Animals1710.Villager.class);
        assertEquals(List.of(0, 1, 1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 9, 9, 10), villager.tasks.taskEntries.stream().map(e -> e.priority).toList());
        assertEquals(0.5F, villager.adjustProbability(0.5F));
        assertEquals(0.85F, villager.adjustProbability(0.95F), 1.0E-6F);
        var sold = new HashSet<Item>();
        for (int i = 0; i < 150; i++) {
            var smith = HostedMob1710.of(Animals1710.Villager.class);
            smith.setProfession(3);
            var trades = smith.getRecipes(null);
            assertEquals(1, trades.size(), "one trade to begin with");
            var trade = (MerchantRecipe) trades.get(0);
            ItemStack buy = trade.getItemToBuy(), sell = trade.getItemToSell();
            assertTrue(buy.getItem() == Items.emerald || sell.getItem() == Items.emerald);
            sold.add(sell.getItem());
            if (sell.getItem() == Items.diamond_sword) assertTrue(ItemStack.mcc$get$stackSize(buy) >= 12 && ItemStack.mcc$get$stackSize(buy) < 14);
        }
        assertTrue(sold.contains(Items.iron_sword) && sold.contains(Items.emerald), sold.toString());
        assertFalse(sold.contains(Items.bread), "a farmer's");
    }

    private static Animals1710.Plain plain(org.kylebeep.legacyconnector.BlocksLevel level) throws ReflectiveOperationException {
        return HostedMob1710.in(Animals1710.Plain.class, level);
    }

    @Test
    void animalsWithoutTheTaskAiFindTheirMateAndTheirYoung() throws ReflectiveOperationException {
        var level = org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of());
        var one = plain(level);
        var two = plain(level);
        assertNull(one.looksFor());
        one.setInLove(null);
        assertNull(one.looksFor(), "the other is not in love");
        two.setInLove(null);
        assertSame(two, one.looksFor());
        one.flees(5);
        assertNull(one.looksFor(), "it runs");
        one.flees(0);
        one.resetInLove();
        one.setGrowingAge(6000);
        two.setGrowingAge(-24000);
        assertSame(two, one.looksFor(), "its young");
        one.meets(two, 2.4F);
        assertTrue(one.stops());
        one.meets(two, 2.6F);
        assertFalse(one.stops());
    }

    @Test
    void animalsWithoutTheTaskAiHaveAChildAfterSixtyTicks() throws ReflectiveOperationException {
        var level = org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of());
        var one = plain(level);
        var two = plain(level);
        one.child = plain(level);
        one.setInLove(null);
        two.setInLove(null);
        for (int i = 0; i < 30; i++) one.meets(two, 2.0F);
        one.meets(two, 3.5F);
        for (int i = 0; i < 59; i++) one.meets(two, 2.0F);
        assertEquals(0, one.getGrowingAge(), "too far away once: it starts again");
        assertSame(one, two.getEntityToAttack());
        one.meets(two, 2.0F);
        assertEquals(6000, one.getGrowingAge());
        assertEquals(6000, two.getGrowingAge());
        assertEquals(-24000, one.child.getGrowingAge());
        assertFalse(one.isInLove() || two.isInLove());
        assertNull(two.getEntityToAttack());
    }

    @Test
    void aPetIsOfItsOwnersTeam() throws ReflectiveOperationException {
        var pet = HostedMob1710.of(Animals1710.Pet.class);
        var owner = HostedMob1710.of(Animals1710.Owner.class);
        var friend = HostedMob1710.of(Animals1710.Cow.class);
        var stranger = HostedMob1710.of(Animals1710.Cow.class);
        owner.friend = friend;
        pet.owner = owner;
        assertFalse(pet.isOnSameTeam(owner), "not tamed");
        pet.setTamed(true);
        assertTrue(pet.isOnSameTeam(owner));
        assertTrue(pet.isOnSameTeam(friend));
        assertFalse(pet.isOnSameTeam(stranger));
    }

    /** entityAge: a player nearby sets it back in each tick, so a squid beside one never comes to rest; without one it rests after five seconds. */
    @Test
    void aSquidRestsOnlyWhereNobodyIsNear() throws ReflectiveOperationException {
        var squid = HostedMob1710.of(Animals1710.Squid.class);
        var host = HostedMob1710.host(squid);
        var way = legacyconnector.v1_7_10.net.minecraft.entity.passive.EntitySquid.class.getDeclaredField("randomMotionVecX");
        way.setAccessible(true);
        for (int i = 0; i < 150; i++) {
            host.setNoActionTime(1); // the game: 0 beside a player, and one more in the step
            host.customServerAiStep();
            assertEquals(1, squid.getAge());
        }
        assertNotEquals(0.0F, way.getFloat(squid));
        host.setNoActionTime(101);
        host.customServerAiStep();
        assertEquals(101, squid.getAge());
        assertEquals(0.0F, way.getFloat(squid));
    }

    /** 1.7.10's old AI counts the idle time only in a step without a path, and stops wandering at a hundred. */
    @Test
    void aCreatureWithNowhereToGoGrowsIdle() throws ReflectiveOperationException {
        var walker = HostedMob1710.in(Animals1710.Walker.class, org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of()).withWorldData().withServer());
        var host = HostedMob1710.host(walker);
        host.setNoActionTime(200);
        walker.step();
        assertEquals(201, walker.getAge());
        host.customServerAiStep(); // the game has counted this step already
        assertEquals(201, walker.getAge());
    }
}
