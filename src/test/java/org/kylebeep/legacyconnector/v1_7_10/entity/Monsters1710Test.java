package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import legacyconnector.v1_7_10.net.minecraft.command.IEntitySelector;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureAttribute;
import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityAIBreakDoor;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.potion.Potion;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.util.EntityDamageSourceIndirect;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Monsters1710;

/** A mod's monster that extends one of the game's keeps what 1.7.10's class did (values read from 1.7.10's bytecode). */
class Monsters1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void nothingDropped() {
        Monsters1710.DROPS.clear();
    }

    private static double base(EntityLivingBase mob, legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes.IAttribute attribute) {
        return mob.getEntityAttribute(attribute).getBaseValue();
    }

    @Test
    void baseValues() throws ReflectiveOperationException {
        var spider = HostedMob1710.of(Monsters1710.Spider.class);
        assertEquals(16.0, base(spider, SharedMonsterAttributes.maxHealth));
        assertEquals(0.800000011920929, base(spider, SharedMonsterAttributes.movementSpeed));
        assertEquals(12.0, base(HostedMob1710.of(Monsters1710.CaveSpider.class), SharedMonsterAttributes.maxHealth));
        assertEquals(6.0, base(HostedMob1710.of(Monsters1710.Blaze.class), SharedMonsterAttributes.attackDamage));
        var enderman = HostedMob1710.of(Monsters1710.Enderman.class);
        assertEquals(40.0, base(enderman, SharedMonsterAttributes.maxHealth));
        assertEquals(0.30000001192092896, base(enderman, SharedMonsterAttributes.movementSpeed));
        assertEquals(7.0, base(enderman, SharedMonsterAttributes.attackDamage));
        var pigman = HostedMob1710.of(Monsters1710.PigZombie.class);
        assertEquals(0.5, base(pigman, SharedMonsterAttributes.movementSpeed));
        assertEquals(5.0, base(pigman, SharedMonsterAttributes.attackDamage));
    }

    @Test
    void sounds() throws ReflectiveOperationException {
        var spider = HostedMob1710.of(Monsters1710.Spider.class);
        assertEquals(List.of("mob.spider.say", "mob.spider.say", "mob.spider.death"), List.of(spider.getLivingSound(), spider.getHurtSound(), spider.getDeathSound()));
        var zombie = HostedMob1710.of(Monsters1710.Zombie.class);
        assertEquals(List.of("mob.zombie.say", "mob.zombie.hurt", "mob.zombie.death"), List.of(zombie.getLivingSound(), zombie.getHurtSound(), zombie.getDeathSound()));
        var skeleton = HostedMob1710.of(Monsters1710.Skeleton.class);
        assertEquals(List.of("mob.skeleton.say", "mob.skeleton.hurt", "mob.skeleton.death"), List.of(skeleton.getLivingSound(), skeleton.getHurtSound(), skeleton.getDeathSound()));
        var pigman = HostedMob1710.of(Monsters1710.PigZombie.class);
        assertEquals(List.of("mob.zombiepig.zpig", "mob.zombiepig.zpighurt", "mob.zombiepig.zpigdeath"), List.of(pigman.getLivingSound(), pigman.getHurtSound(), pigman.getDeathSound()));
        var blaze = HostedMob1710.of(Monsters1710.Blaze.class);
        assertEquals(List.of("mob.blaze.breathe", "mob.blaze.hit", "mob.blaze.death"), List.of(blaze.getLivingSound(), blaze.getHurtSound(), blaze.getDeathSound()));
        var enderman = HostedMob1710.of(Monsters1710.Enderman.class);
        assertEquals("mob.endermen.idle", enderman.getLivingSound());
        enderman.setScreaming(true);
        assertEquals("mob.endermen.scream", enderman.getLivingSound());
        // the names the game plays; a golem's plays nothing
        assertEquals(net.minecraft.sounds.SoundEvents.SPIDER_AMBIENT, org.kylebeep.legacyconnector.v1_7_10.bridge.SoundBridge.sound("mob.spider.say"));
        assertNull(org.kylebeep.legacyconnector.v1_7_10.bridge.SoundBridge.sound(HostedMob1710.of(Monsters1710.Golem.class).getLivingSound()));
    }

    @Test
    void undeadAndArthropods() throws ReflectiveOperationException {
        assertEquals(EnumCreatureAttribute.UNDEAD, HostedMob1710.of(Monsters1710.Zombie.class).getCreatureAttribute());
        assertEquals(EnumCreatureAttribute.UNDEAD, HostedMob1710.of(Monsters1710.PigZombie.class).getCreatureAttribute());
        assertEquals(EnumCreatureAttribute.UNDEAD, HostedMob1710.of(Monsters1710.Skeleton.class).getCreatureAttribute());
        assertEquals(EnumCreatureAttribute.ARTHROPOD, HostedMob1710.of(Monsters1710.CaveSpider.class).getCreatureAttribute());
    }

    @Test
    void aSpiderClimbsAndTakesNoPoison() throws ReflectiveOperationException {
        var spider = HostedMob1710.of(Monsters1710.Spider.class);
        var host = HostedMob1710.host(spider);
        assertFalse(host.onClimbable());
        spider.setBesideClimbableBlock(true);
        assertTrue(spider.isOnLadder());
        assertTrue(host.onClimbable(), "the game asks the spider");
        assertFalse(spider.isPotionApplicable(new PotionEffect(Potion.poison.id, 100)));
        assertTrue(spider.isPotionApplicable(new PotionEffect(Potion.moveSlowdown.id, 100)));
    }

    @Test
    void aZombieChildIsSmallAndFast() throws ReflectiveOperationException {
        var zombie = HostedMob1710.of(Monsters1710.Zombie.class);
        var host = HostedMob1710.host(zombie);
        var speed = zombie.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        assertEquals(0.23000000417232513, speed.getAttributeValue(), 1.0E-9);
        assertEquals(0.6F, host.width);
        zombie.setChild(true);
        zombie.setChild(true); // the bonus counts once
        assertEquals(0.23000000417232513 * 1.5, speed.getAttributeValue(), 1.0E-9);
        assertEquals(0.3F, host.width);
        assertEquals(0.9F, host.height);
        zombie.setChild(false);
        assertEquals(0.23000000417232513, speed.getAttributeValue(), 1.0E-9);
        assertEquals(0.6F, host.width);
    }

    @Test
    void onlyChosenZombiesBreakDoors() throws ReflectiveOperationException {
        var zombie = HostedMob1710.of(Monsters1710.Zombie.class);
        assertEquals(List.of(0, 2, 4, 5, 6, 7, 8, 8), zombie.tasks.taskEntries.stream().map(e -> e.priority).toList());
        zombie.func_146070_a(true);
        assertEquals(1, zombie.tasks.taskEntries.stream().filter(e -> e.priority == 1 && e.action instanceof EntityAIBreakDoor).count());
        zombie.func_146070_a(false);
        assertTrue(zombie.tasks.taskEntries.stream().noneMatch(e -> e.action instanceof EntityAIBreakDoor));
    }

    @Test
    void aCreeperDoesNotBite() throws ReflectiveOperationException {
        assertTrue(HostedMob1710.of(Monsters1710.Creeper.class).attackEntityAsMob(null));
    }

    @Test
    void aGolemTakesNoFallDamage() throws ReflectiveOperationException {
        var golem = HostedMob1710.of(Monsters1710.Golem.class);
        golem.fall(30.0F);
        assertEquals(0, golem.hits);
    }

    @Test
    void anEndermanDodgesWhatIsShot() throws ReflectiveOperationException {
        var enderman = HostedMob1710.of(Monsters1710.Enderman.class);
        assertTrue(enderman.attackEntityFrom(new EntityDamageSourceIndirect("arrow", null, null), 4.0F));
        assertEquals(3, enderman.teleports, "it stops at the first place it found");
        assertEquals(enderman.getMaxHealth(), enderman.getHealth());
        assertTrue(enderman.isScreaming());
    }

    @Test
    void theParentsExtraDrops() throws ReflectiveOperationException {
        var spider = HostedMob1710.of(Monsters1710.SilkSpider.class);
        for (int i = 0; i < 200; i++) spider.dropFewItems(true, 0);
        assertEquals(Set.of(Items.spider_eye), Set.copyOf(Monsters1710.DROPS), "no loot of the modern spider for a mod that drops nothing");
        Monsters1710.DROPS.clear();
        for (int i = 0; i < 200; i++) spider.dropFewItems(false, 0);
        assertEquals(List.of(), Monsters1710.DROPS);

        var zombie = HostedMob1710.of(Monsters1710.Zombie.class);
        for (int i = 0; i < 200; i++) zombie.dropRareDrop(0);
        assertEquals(Set.of(Items.iron_ingot, Items.carrot, Items.potato), Set.copyOf(Monsters1710.DROPS));
        Monsters1710.DROPS.clear();
        for (int i = 0; i < 50; i++) zombie.dropFewItems(false, 0);
        assertEquals(Set.of(Items.rotten_flesh), Set.copyOf(Monsters1710.DROPS));
        Monsters1710.DROPS.clear();

        var skeleton = HostedMob1710.of(Monsters1710.Skeleton.class);
        for (int i = 0; i < 50; i++) skeleton.dropFewItems(false, 0);
        assertEquals(Set.of(Items.arrow, Items.bone), Set.copyOf(Monsters1710.DROPS));
        Monsters1710.DROPS.clear();
        skeleton.dropRareDrop(0);
        assertEquals(List.of(), Monsters1710.DROPS);
        skeleton.setSkeletonType(1);
        skeleton.dropRareDrop(0);
        assertEquals(List.of(Items.skull), Monsters1710.DROPS);
    }

    @Test
    void theRecordsOfACreeperAreARow() {
        int first = legacyconnector.v1_7_10.net.minecraft.item.Item.getIdFromItem(Items.record_13);
        int last = legacyconnector.v1_7_10.net.minecraft.item.Item.getIdFromItem(Items.record_wait);
        assertEquals(11, last - first);
        var names = new TreeSet<String>();
        for (int id = first; id <= last; id++) names.add(legacyconnector.v1_7_10.net.minecraft.item.Item.getItemById(id).getUnlocalizedName() + id);
        assertEquals(12, names.size());
    }

    @Test
    void aFreeAnimalIsAliveAndNeitherRidesNorIsRidden() throws ReflectiveOperationException {
        var mount = HostedMob1710.of(Monsters1710.Spider.class);
        var rider = HostedMob1710.of(Monsters1710.Zombie.class);
        assertTrue(IEntitySelector.field_152785_b.isEntityApplicable(mount));
        var chair = HostedMob1710.host(mount);
        ((HostedMob1710) rider.mcc$entity).setHealth(0.0F);
        assertFalse(IEntitySelector.field_152785_b.isEntityApplicable(rider));
        assertFalse(chair.isVehicle());
    }
}
