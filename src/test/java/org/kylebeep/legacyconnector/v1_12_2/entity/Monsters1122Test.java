package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIAttackRangedBow;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAIBreakDoor;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityMoveHelper;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.init.MobEffects;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.EntityDamageSourceIndirect;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Monsters1122;

/** A mod's monster that extends one of the game's keeps what 1.12.2's class did (values read from 1.12.2's bytecode). */
class Monsters1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static List<Integer> tasks(EntityLiving mob) {
        return legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(mob.tasks).stream().map(e -> e.priority).sorted().toList();
    }

    private static List<Integer> targets(EntityLiving mob) {
        return legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(mob.targetTasks).stream().map(e -> e.priority).sorted().toList();
    }

    /** The host asks what the game's class declares, a mod's own method first, and nothing for a mob that extends none of them. */
    @Test
    void theHostAsksTheGamesClassesToo() throws ReflectiveOperationException {
        assertTrue(Hosts1122.answers(Monsters1122.Spider.class, "isOnLadder"));
        assertFalse(Hosts1122.overrides(Monsters1122.Spider.class, "isOnLadder"));
        assertFalse(Hosts1122.answers(Monsters1122.Plain.class, "isOnLadder"));
        assertTrue(Hosts1122.answers(Monsters1122.Ghast.class, "travel", float.class, float.class, float.class), "a ghast flies");
        assertFalse(Hosts1122.answers(Monsters1122.Zombie.class, "travel", float.class, float.class, float.class));

        var spider = HostedMob1122.of(Monsters1122.Spider.class);
        assertFalse(HostedMob1122.host(spider).onClimbable());
        spider.setBesideClimbableBlock(true);
        assertTrue(HostedMob1122.host(spider).onClimbable());
        var walking = HostedMob1122.of(Monsters1122.WalkingSpider.class);
        walking.setBesideClimbableBlock(true);
        assertFalse(HostedMob1122.host(walking).onClimbable());
    }

    @Test
    void experience() throws ReflectiveOperationException {
        assertEquals(10, HostedMob1122.of(Monsters1122.Blaze.class).points());
        assertEquals(5, HostedMob1122.of(Monsters1122.Ghast.class).points());
        assertEquals(3, HostedMob1122.of(Monsters1122.Endermite.class).points());
        assertEquals(5, HostedMob1122.of(Monsters1122.Zombie.class).points());
    }

    @Test
    void whatTheyDoAllDay() throws ReflectiveOperationException {
        var blaze = HostedMob1122.of(Monsters1122.Blaze.class);
        assertEquals(List.of(4, 5, 7, 8, 8), tasks(blaze));
        assertEquals(List.of(1, 2), targets(blaze));
        var ghast = HostedMob1122.of(Monsters1122.Ghast.class);
        assertEquals(List.of(5, 7, 7), tasks(ghast));
        assertEquals(List.of(1), targets(ghast));
        assertNotSame(EntityMoveHelper.class, ghast.getMoveHelper().getClass(), "it flies by its own helper");
        var enderman = HostedMob1122.of(Monsters1122.Enderman.class);
        assertEquals(List.of(0, 2, 7, 8, 8, 10, 11), tasks(enderman));
        assertEquals(List.of(1, 2, 3), targets(enderman));
        var silverfish = HostedMob1122.of(Monsters1122.Silverfish.class);
        assertEquals(List.of(1, 3, 4, 5), tasks(silverfish));
        assertEquals(List.of(1, 2), targets(silverfish));
        assertEquals(List.of(1, 2), targets(HostedMob1122.of(Monsters1122.PigZombie.class)));
    }

    @Test
    void aZombieChildIsFast() throws ReflectiveOperationException {
        var zombie = HostedMob1122.of(Monsters1122.Zombie.class);
        var speed = zombie.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        assertEquals(0.23000000417232513, speed.getAttributeValue(), 1.0E-9);
        zombie.setChild(true);
        zombie.setChild(true); // the bonus counts once
        assertEquals(0.23000000417232513 * 1.5, speed.getAttributeValue(), 1.0E-9);
        zombie.setChild(false);
        assertEquals(0.23000000417232513, speed.getAttributeValue(), 1.0E-9);
    }

    @Test
    void onlyChosenZombiesBreakDoors() throws ReflectiveOperationException {
        var zombie = HostedMob1122.of(Monsters1122.Zombie.class);
        assertTrue(legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(zombie.tasks).stream().noneMatch(e -> e.action instanceof EntityAIBreakDoor));
        zombie.setBreakDoorsAItask(true);
        zombie.setBreakDoorsAItask(true);
        assertEquals(1, legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(zombie.tasks).stream().filter(e -> e.priority == 1 && e.action instanceof EntityAIBreakDoor).count());
        zombie.setBreakDoorsAItask(false);
        assertTrue(legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.mcc$get$taskEntries(zombie.tasks).stream().noneMatch(e -> e.action instanceof EntityAIBreakDoor));
    }

    @Test
    void headsForAChargedCreeper() throws ReflectiveOperationException {
        assertEquals(Items.SKULL, HostedMob1122.of(Monsters1122.Zombie.class).getSkullDrop().getItem());
        assertTrue(HostedMob1122.of(Monsters1122.Husk.class).getSkullDrop().isEmpty());
        assertTrue(HostedMob1122.of(Monsters1122.PigZombie.class).getSkullDrop().isEmpty());
    }

    /** The task the archer runs is the old game's: the modern one is for the modern game's monsters only. */
    @Test
    void anArcherWithABowShoots() throws ReflectiveOperationException {
        var skeleton = HostedMob1122.of(Monsters1122.Skeleton.class);
        var task = new EntityAIAttackRangedBow(skeleton, 1.0D, 20, 15.0F);
        assertFalse(task.shouldExecute());
        skeleton.setAttackTarget(HostedMob1122.of(Monsters1122.Zombie.class));
        assertFalse(task.shouldExecute(), "no bow");
        skeleton.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        assertTrue(task.shouldExecute());
    }

    @Test
    void anEndermanDodgesWhatIsShot() throws ReflectiveOperationException {
        var enderman = HostedMob1122.of(Monsters1122.Enderman.class);
        assertTrue(enderman.attackEntityFrom(new EntityDamageSourceIndirect("arrow", null, null), 4.0F));
        assertEquals(3, enderman.teleports, "it stops at the first place it found");
        assertEquals(enderman.getMaxHealth(), enderman.getHealth());
    }

    @Test
    void anEndermanScreamsAtItsTargetAndRuns() throws ReflectiveOperationException {
        var enderman = HostedMob1122.of(Monsters1122.Enderman.class);
        var speed = enderman.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        double walking = speed.getAttributeValue();
        enderman.setAttackTarget(HostedMob1122.of(Monsters1122.Zombie.class));
        assertTrue(enderman.isScreaming());
        assertEquals(walking + 0.15000000596046448, speed.getAttributeValue(), 1.0E-9);
        enderman.setAttackTarget(null);
        assertFalse(enderman.isScreaming());
        assertEquals(walking, speed.getAttributeValue(), 1.0E-9);
    }

    @Test
    void aCreeperDoesNotBite() throws ReflectiveOperationException {
        assertTrue(HostedMob1122.of(Monsters1122.Creeper.class).attackEntityAsMob(null));
    }

    @Test
    void aSpiderTakesNoPoison() throws ReflectiveOperationException {
        var spider = HostedMob1122.of(Monsters1122.Spider.class);
        assertFalse(spider.isPotionApplicable(new PotionEffect(MobEffects.POISON, 100)));
        assertTrue(spider.isPotionApplicable(new PotionEffect(MobEffects.SLOWNESS, 100)));
    }

    @Test
    void aWitchHardlyFeelsMagic() throws ReflectiveOperationException {
        var witch = HostedMob1122.in(Monsters1122.Witch.class, org.kylebeep.legacyconnector.BlocksLevel.of(java.util.Map.of()).withWorldData().withDamage());
        assertEquals(1.5F, witch.applyPotionDamageCalculations(DamageSource.MAGIC, 10.0F), 1.0E-5F);
        assertFalse(witch.isDrinkingPotion());
        witch.setDrinkingPotion(true);
        assertTrue(witch.isDrinkingPotion());
    }

    @Test
    void aWitherOfAMod() throws ReflectiveOperationException {
        var wither = HostedMob1122.of(Monsters1122.Wither.class);
        assertEquals(List.of(0, 1, 2, 5, 6, 7), tasks(wither));
        assertEquals(List.of(1, 2), targets(wither));
        assertEquals(50, wither.points());
        assertEquals(300.0F, wither.getMaxHealth());
        assertFalse(wither.isNonBoss());

        wither.ignite();
        assertEquals(220, wither.getInvulTime());
        assertEquals(100.0F, wither.getHealth());
        assertFalse(wither.attackEntityFrom(DamageSource.GENERIC, 5.0F), "nothing hurts it while it charges");
        assertEquals(100.0F, wither.getHealth());
        assertTrue(wither.isArmored(), "under half its health");
        wither.setInvulTime(0);
        assertFalse(wither.attackEntityFrom(DamageSource.DROWN, 5.0F));
        wither.updateWatchedTargetId(1, 77);
        assertEquals(77, wither.getWatchedTargetId(1));
        assertEquals(0, wither.getWatchedTargetId(2));
    }

    @Test
    void aVexOfAMod() throws ReflectiveOperationException {
        var vex = HostedMob1122.of(Monsters1122.Vex.class);
        assertEquals(List.of(0, 4, 8, 9, 10), tasks(vex));
        assertEquals(List.of(1, 2, 3), targets(vex));
        assertEquals(3, vex.points());
        assertNotSame(EntityMoveHelper.class, vex.getMoveHelper().getClass(), "it flies by its own helper");
        assertFalse(vex.isCharging());
        vex.setCharging(true);
        assertTrue(vex.isCharging());
    }

    @Test
    void aVindicatorNamedJohnny() throws ReflectiveOperationException {
        var vindicator = HostedMob1122.of(Monsters1122.Vindicator.class);
        assertEquals(List.of(0, 4, 8, 9, 10), tasks(vindicator));
        assertEquals(List.of(1, 2, 3, 3, 4), targets(vindicator));
    }

    /** A weakened zombie villager is cured by a golden apple; the time runs down to a villager. */
    @Test
    void aZombieVillagerOfAModIsCured() throws ReflectiveOperationException {
        var zombie = HostedMob1122.of(Monsters1122.ZombieVillager.class);
        assertTrue(zombie.getSkullDrop().isEmpty());
        assertFalse(zombie.isConverting());
        var starter = new java.util.UUID(1, 2);
        zombie.mcc$startConverting(starter, 3600);
        assertTrue(zombie.isConverting());
        assertEquals(3600, legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager.mcc$get$conversionTime(zombie));
        assertEquals(starter, legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager.mcc$get$converstionStarter(zombie));
        var tag = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
        zombie.writeEntityToNBT(tag);
        assertEquals(3600, tag.getInteger("ConversionTime"));
    }
}
