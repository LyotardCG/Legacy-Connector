package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyEntityHost;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHosts;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyItemHost;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyMobHost;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyMonsterHost;
import org.kylebeep.legacyconnector.v1_7_10.entity.LegacyProjectileHost;

/** Which of the level's entities a 1.7.10 search by class looks at. */
class EntitySearch1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aSearchAsksForEveryHostOfTheClass() {
        for (Class<?> type : new Class<?>[] {Entity.class, EntityLivingBase.class, EntityZombie.class, EntityPlayer.class, EntityItem.class, EntityArrow.class}) {
            Class<?> host = switch (LegacyHosts.kindOf(type)) {
                case ENTITY -> LegacyEntityHost.class;
                case PROJECTILE -> LegacyProjectileHost.class;
                case ITEM -> LegacyItemHost.class;
                case MOB -> LegacyMobHost.class;
                case MONSTER -> LegacyMonsterHost.class;
            };
            assertTrue(EntityBridge.modernBase(type).isAssignableFrom(host), type.getName());
        }
    }

    @Test
    void entitiesThatHostNothing() {
        assertEquals(net.minecraft.world.entity.Entity.class, EntityBridge.wanted(Entity.class).modern());
        assertEquals(LivingEntity.class, EntityBridge.wanted(EntityZombie.class).modern());
        // a mod's class extending the player may be hosted by a mob, a view of it is of a player
        assertEquals(LivingEntity.class, EntityBridge.modernBase(EntityPlayer.class));
        assertEquals(Player.class, EntityBridge.wanted(EntityPlayer.class).modern());
        assertFalse(EntityBridge.wanted(EntityZombie.class).hostsOnly());
    }
}
