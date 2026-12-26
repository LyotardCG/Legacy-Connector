package org.kylebeep.legacyconnector.v1_12_2.bridge;

import org.kylebeep.legacyconnector.v1_12_2.entity.HorseHost1122;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.entity.EntityHost1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.Hosts1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.ItemHost1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.MobHost1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.MonsterHost1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.ProjectileHost1122;

/** Which of the level's entities a 1.12.2 search by class looks at. */
class EntitySearch1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aSearchAsksForEveryHostOfTheClass() {
        for (Class<?> type : new Class<?>[] {Entity.class, EntityLivingBase.class, EntityZombie.class, EntityPlayer.class, EntityItem.class, EntityArrow.class}) {
            Class<?> host = switch (Hosts1122.kindOf(type)) {
                case ENTITY -> EntityHost1122.class;
                case PROJECTILE -> ProjectileHost1122.class;
                case ITEM -> ItemHost1122.class;
                case MOB -> MobHost1122.class;
                case HORSE -> HorseHost1122.class;
                case MONSTER -> MonsterHost1122.class;
            };
            assertTrue(EntityBridge1122.modernBase(type).isAssignableFrom(host), type.getName());
        }
    }

    @Test
    void entitiesThatHostNothing() {
        assertEquals(net.minecraft.world.entity.Entity.class, EntityBridge1122.wanted(Entity.class).modern());
        assertEquals(LivingEntity.class, EntityBridge1122.wanted(EntityZombie.class).modern());
        assertEquals(ItemEntity.class, EntityBridge1122.wanted(EntityItem.class).modern());
        // a mod's class extending the player may be hosted by a mob, a view of it is of a player
        assertEquals(LivingEntity.class, EntityBridge1122.modernBase(EntityPlayer.class));
        assertEquals(Player.class, EntityBridge1122.wanted(EntityPlayer.class).modern());
        assertFalse(EntityBridge1122.wanted(EntityZombie.class).hostsOnly());
    }
}
